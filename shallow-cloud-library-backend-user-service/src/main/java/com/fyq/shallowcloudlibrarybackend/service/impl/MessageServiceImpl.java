package com.fyq.shallowcloudlibrarybackend.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.exception.BusinessException;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.mapper.MessageMapper;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserMessageAddRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserMessageQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserMessageReadAllRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.Message;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.enums.MessageTypeEnum;
import com.fyq.shallowcloudlibrarybackend.model.vo.MessageVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserVO;
import com.fyq.shallowcloudlibrarybackend.service.MessageService;
import com.fyq.shallowcloudlibrarybackend.service.MessageUnreadSseService;
import com.fyq.shallowcloudlibrarybackend.service.UserService;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class MessageServiceImpl extends ServiceImpl<MessageMapper, Message> implements MessageService {

    private static final int MAX_PAGE_SIZE = 50;

    private static final int MESSAGE_STATE_UNREAD = 0;

    private static final int MESSAGE_STATE_READ = 1;

    private final UserService userService;

    private final MessageUnreadSseService messageUnreadSseService;

    public MessageServiceImpl(UserService userService, MessageUnreadSseService messageUnreadSseService) {
        this.userService = userService;
        this.messageUnreadSseService = messageUnreadSseService;
    }

    @Override
    public Page<MessageVO> listMessageVOByPage(UserMessageQueryRequest queryRequest, User loginUser) {
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);
        ThrowUtils.throwIf(queryRequest == null, ErrorCode.PARAMS_ERROR);

        long current = Math.max(1, queryRequest.getCurrent());
        long pageSize = Math.max(1, Math.min(MAX_PAGE_SIZE, queryRequest.getPageSize()));

        Page<Message> messagePage = this.page(new Page<>(current, pageSize),
                buildQueryWrapper(queryRequest, loginUser.getId()));

        Page<MessageVO> messageVOPage = new Page<>(current, pageSize, messagePage.getTotal());
        List<Message> records = messagePage.getRecords();
        if (CollUtil.isEmpty(records)) {
            messageVOPage.setRecords(Collections.emptyList());
            return messageVOPage;
        }

        Set<Long> senderIdSet = records.stream()
                .map(Message::getSenderId)
                .filter(Objects::nonNull)
                .filter(id -> id > 0)
                .collect(Collectors.toSet());

        List<User> senderList = senderIdSet.isEmpty() ? Collections.emptyList() : userService.listByIds(senderIdSet);
        Map<Long, UserVO> senderMap = senderList.stream()
                .collect(Collectors.toMap(User::getId, userService::getUserVO, (a, b) -> a));

        List<MessageVO> messageVOList = records.stream().map(message -> {
            MessageVO messageVO = MessageVO.objToVo(message);
            messageVO.setSender(senderMap.get(message.getSenderId()));
            return messageVO;
        }).collect(Collectors.toList());

        messageVOPage.setRecords(messageVOList);
        return messageVOPage;
    }

    @Override
    public boolean readMessage(Long id, User loginUser) {
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);
        ThrowUtils.throwIf(id == null || id <= 0, ErrorCode.PARAMS_ERROR);

        Message message = this.getById(id);
        ThrowUtils.throwIf(message == null, ErrorCode.NOT_FOUND_ERROR, "消息不存在");
        ThrowUtils.throwIf(!Objects.equals(message.getUserId(), loginUser.getId()), ErrorCode.NO_AUTH_ERROR);

        if (Objects.equals(message.getMessageState(), MESSAGE_STATE_READ)) {
            return true;
        }

        boolean result = this.lambdaUpdate()
                .eq(Message::getId, id)
                .eq(Message::getUserId, loginUser.getId())
                .set(Message::getMessageState, MESSAGE_STATE_READ)
                .update();
        if (result) {
            pushUnreadCount(loginUser.getId());
        }
        return result;
    }

    @Override
    public boolean readAll(UserMessageReadAllRequest readAllRequest, User loginUser) {
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);

        UserMessageReadAllRequest safeRequest = readAllRequest == null ? new UserMessageReadAllRequest() : readAllRequest;
        String messageType = safeRequest.getMessageType();
        List<String> messageTypeList = safeRequest.getMessageTypeList();

        var updateChain = this.lambdaUpdate()
                .eq(Message::getUserId, loginUser.getId())
                .eq(Message::getMessageState, MESSAGE_STATE_UNREAD)
                .set(Message::getMessageState, MESSAGE_STATE_READ);

        if (CollUtil.isNotEmpty(messageTypeList)) {
            updateChain.in(Message::getMessageType, messageTypeList);
        } else if (StrUtil.isNotBlank(messageType)) {
            updateChain.eq(Message::getMessageType, messageType);
        }

        boolean result = updateChain.update();
        if (result) {
            pushUnreadCount(loginUser.getId());
        }
        return result;
    }

    @Override
    public long countUnread(User loginUser) {
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);
        return this.lambdaQuery()
                .eq(Message::getUserId, loginUser.getId())
                .eq(Message::getMessageState, MESSAGE_STATE_UNREAD)
                .count();
    }

    @Override
    public void addMessage(UserMessageAddRequest addRequest) {
        ThrowUtils.throwIf(addRequest == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(addRequest.getUserId() == null || addRequest.getUserId() <= 0,
                ErrorCode.PARAMS_ERROR, "消息接收用户不能为空");
        ThrowUtils.throwIf(StrUtil.isBlank(addRequest.getContent()), ErrorCode.PARAMS_ERROR, "消息内容不能为空");
        ThrowUtils.throwIf(addRequest.getContent().length() > 512, ErrorCode.PARAMS_ERROR, "消息内容过长");

        String messageType = StrUtil.blankToDefault(addRequest.getMessageType(), MessageTypeEnum.SYSTEM.getValue());
        MessageTypeEnum messageTypeEnum = MessageTypeEnum.getEnumByValue(messageType);
        ThrowUtils.throwIf(messageTypeEnum == null, ErrorCode.PARAMS_ERROR, "消息类型非法");

        Integer messageState = addRequest.getMessageState();
        if (messageState == null) {
            messageState = MESSAGE_STATE_UNREAD;
        }
        ThrowUtils.throwIf(!Objects.equals(messageState, MESSAGE_STATE_UNREAD)
                        && !Objects.equals(messageState, MESSAGE_STATE_READ),
                ErrorCode.PARAMS_ERROR, "消息状态非法");

        Message message = new Message();
        message.setUserId(addRequest.getUserId());
        message.setContent(addRequest.getContent().trim());
        message.setMessageType(messageTypeEnum.getValue());
        message.setMessageState(messageState);
        message.setSenderId(addRequest.getSenderId());
        message.setPictureId(addRequest.getPictureId());
        message.setCommentId(addRequest.getCommentId());
        message.setCreateTime(new Date());

        boolean result = this.save(message);
        ThrowUtils.throwIf(!result, new BusinessException(ErrorCode.OPERATION_ERROR, "创建消息失败"));
        pushUnreadCount(addRequest.getUserId());
    }

    @Override
    public Message getMessageByUser(Long id, Long userId) {
        ThrowUtils.throwIf(id == null || id <= 0, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(userId == null || userId <= 0, ErrorCode.PARAMS_ERROR);
        return this.lambdaQuery()
                .eq(Message::getId, id)
                .eq(Message::getUserId, userId)
                .one();
    }

    @Override
    public boolean markReadByUser(Long id, Long userId) {
        ThrowUtils.throwIf(id == null || id <= 0, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(userId == null || userId <= 0, ErrorCode.PARAMS_ERROR);
        boolean result = this.lambdaUpdate()
                .eq(Message::getId, id)
                .eq(Message::getUserId, userId)
                .set(Message::getMessageState, MESSAGE_STATE_READ)
                .update();
        if (result) {
            pushUnreadCount(userId);
        }
        return result;
    }

    private QueryWrapper<Message> buildQueryWrapper(UserMessageQueryRequest queryRequest, Long userId) {
        QueryWrapper<Message> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userId", userId);

        String messageType = queryRequest.getMessageType();
        List<String> messageTypeList = queryRequest.getMessageTypeList();
        Integer messageState = queryRequest.getMessageState();

        if (CollUtil.isNotEmpty(messageTypeList)) {
            queryWrapper.in("messageType", messageTypeList);
        } else if (StrUtil.isNotBlank(messageType)) {
            queryWrapper.eq("messageType", messageType);
        }

        queryWrapper.eq(ObjUtil.isNotNull(messageState), "messageState", messageState);
        queryWrapper.orderByDesc("createTime");
        return queryWrapper;
    }

    private void pushUnreadCount(Long userId) {
        if (userId == null || userId <= 0) {
            return;
        }
        long unreadCount = this.lambdaQuery()
                .eq(Message::getUserId, userId)
                .eq(Message::getMessageState, MESSAGE_STATE_UNREAD)
                .count();
        messageUnreadSseService.pushUnreadCount(userId, unreadCount);
    }
}
