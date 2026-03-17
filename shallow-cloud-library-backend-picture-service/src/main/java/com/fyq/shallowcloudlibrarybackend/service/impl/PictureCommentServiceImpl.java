package com.fyq.shallowcloudlibrarybackend.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.constant.UserConstant;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.manager.UserMessageManager;
import com.fyq.shallowcloudlibrarybackend.mapper.PictureCommentMapper;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureCommentQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.Picture;
import com.fyq.shallowcloudlibrarybackend.model.entity.PictureComment;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.PictureCommentVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserVO;
import com.fyq.shallowcloudlibrarybackend.service.PictureCommentService;
import com.fyq.shallowcloudlibrarybackend.service.PictureService;
import org.fyq.shallowcloudlibrarybackendserviceclient.service.UserFeignClient;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class PictureCommentServiceImpl extends ServiceImpl<PictureCommentMapper, PictureComment> implements PictureCommentService {

    private final PictureService pictureService;

    private final UserFeignClient userFeignClient;

    private final UserMessageManager userMessageManager;

    public PictureCommentServiceImpl(PictureService pictureService,
                                     UserFeignClient userFeignClient,
                                     UserMessageManager userMessageManager) {
        this.pictureService = pictureService;
        this.userFeignClient = userFeignClient;
        this.userMessageManager = userMessageManager;
    }

    @Override
    public PictureComment addComment(Long pictureId, String content, User loginUser) {
        Picture picture = validatePictureAndUser(pictureId, loginUser);
        ThrowUtils.throwIf(StrUtil.isBlank(content), ErrorCode.PARAMS_ERROR, "评论内容不能为空");
        ThrowUtils.throwIf(content.length() > 500, ErrorCode.PARAMS_ERROR, "评论内容过长");

        PictureComment pictureComment = new PictureComment();
        pictureComment.setPictureId(pictureId);
        pictureComment.setUserId(loginUser.getId());
        pictureComment.setContent(content.trim());
        boolean result = this.save(pictureComment);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "发表评论失败");

        userMessageManager.sendCommentNotification(picture, loginUser.getId(), pictureComment.getId(), pictureComment.getContent());
        return pictureComment;
    }

    @Override
    public boolean deleteComment(Long commentId, User loginUser) {
        ThrowUtils.throwIf(commentId == null || commentId <= 0, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);

        PictureComment pictureComment = this.getById(commentId);
        ThrowUtils.throwIf(pictureComment == null, ErrorCode.NOT_FOUND_ERROR, "评论不存在");

        boolean canDelete = Objects.equals(pictureComment.getUserId(), loginUser.getId())
                || UserConstant.ADMIN_ROLE.equals(loginUser.getUserRole());
        ThrowUtils.throwIf(!canDelete, ErrorCode.NO_AUTH_ERROR, "无权限删除该评论");
        return this.removeById(commentId);
    }

    @Override
    public Page<PictureCommentVO> listCommentVOByPage(PictureCommentQueryRequest queryRequest) {
        ThrowUtils.throwIf(queryRequest == null || queryRequest.getPictureId() == null
                || queryRequest.getPictureId() <= 0, ErrorCode.PARAMS_ERROR);

        Long pictureId = queryRequest.getPictureId();
        ThrowUtils.throwIf(pictureService.getById(pictureId) == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");

        long current = Math.max(1, queryRequest.getCurrent());
        long pageSize = Math.max(1, Math.min(50, queryRequest.getPageSize()));

        Page<PictureComment> pictureCommentPage = this.lambdaQuery()
                .eq(PictureComment::getPictureId, pictureId)
                .orderByDesc(PictureComment::getCreateTime)
                .page(new Page<>(current, pageSize));

        List<PictureComment> records = pictureCommentPage.getRecords();
        Page<PictureCommentVO> voPage = new Page<>(current, pageSize, pictureCommentPage.getTotal());
        if (records == null || records.isEmpty()) {
            voPage.setRecords(Collections.emptyList());
            return voPage;
        }

        Set<Long> userIds = records.stream()
                .map(PictureComment::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        List<User> users = userIds.isEmpty() ? Collections.emptyList() : userFeignClient.listByIds(userIds);
        if (users == null) {
            users = Collections.emptyList();
        }
        Map<Long, UserVO> userVOMap = users.stream()
                .collect(Collectors.toMap(User::getId, userFeignClient::getUserVO, (a, b) -> a));

        List<PictureCommentVO> voList = records.stream().map(comment -> {
            PictureCommentVO pictureCommentVO = PictureCommentVO.objToVo(comment);
            pictureCommentVO.setUser(userVOMap.get(comment.getUserId()));
            return pictureCommentVO;
        }).collect(Collectors.toList());

        voPage.setRecords(voList);
        return voPage;
    }

    @Override
    public long countByPictureId(Long pictureId) {
        if (pictureId == null || pictureId <= 0) {
            return 0L;
        }
        return this.lambdaQuery()
                .eq(PictureComment::getPictureId, pictureId)
                .count();
    }

    private Picture validatePictureAndUser(Long pictureId, User loginUser) {
        ThrowUtils.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);
        Picture picture = pictureService.getById(pictureId);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        return picture;
    }
}
