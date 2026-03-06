package com.fyq.shallowcloudlibrarybackend.websocket;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.service.UserService;
import com.fyq.shallowcloudlibrarybackend.websocket.model.PictureEditActionEnum;
import com.fyq.shallowcloudlibrarybackend.websocket.model.PictureEditMessageTypeEnum;
import com.fyq.shallowcloudlibrarybackend.websocket.model.PictureEditRequestMessage;
import com.fyq.shallowcloudlibrarybackend.websocket.model.PictureEditResponseMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 图片协同编辑 WebSocket 处理器
 */
@Slf4j
@Component
public class PictureEditHandler extends TextWebSocketHandler {

    private final UserService userService;

    private final ObjectMapper objectMapper;

    /**
     * key: pictureId, value: 当前正在编辑中的用户 id
     */
    private final Map<Long, Long> pictureEditingUsers = new ConcurrentHashMap<>();

    /**
     * key: pictureId, value: 当前图片相关的连接会话
     */
    private final Map<Long, Set<WebSocketSession>> pictureSessions = new ConcurrentHashMap<>();

    public PictureEditHandler(UserService userService) {
        this.userService = userService;
        this.objectMapper = buildObjectMapper();
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        User user = getSessionUser(session);
        Long pictureId = getPictureId(session);
        pictureSessions.putIfAbsent(pictureId, ConcurrentHashMap.newKeySet());
        pictureSessions.get(pictureId).add(session);
        broadcastToPicture(pictureId, PictureEditResponseMessage.info(userService.getUserVO(user),
                String.format("用户 %s 加入协同编辑", user.getUserName())));
        notifyCurrentEditor(session, pictureId);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        PictureEditRequestMessage requestMessage = JSONUtil.toBean(message.getPayload(), PictureEditRequestMessage.class);
        String type = requestMessage.getType();
        if (PictureEditMessageTypeEnum.ENTER_EDIT.getValue().equals(type)) {
            handleEnterEdit(session);
            return;
        }
        if (PictureEditMessageTypeEnum.EDIT_ACTION.getValue().equals(type)) {
            handleEditAction(session, requestMessage);
            return;
        }
        if (PictureEditMessageTypeEnum.EXIT_EDIT.getValue().equals(type)) {
            handleExitEdit(session);
            return;
        }
        sendMessage(session, PictureEditResponseMessage.error("不支持的协同消息类型"));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        User user = getSessionUser(session);
        Long pictureId = getPictureId(session);
        boolean released = releaseEditingIfNecessary(user, pictureId);
        Set<WebSocketSession> sessions = pictureSessions.get(pictureId);
        if (CollUtil.isNotEmpty(sessions)) {
            sessions.remove(session);
            if (sessions.isEmpty()) {
                pictureSessions.remove(pictureId);
            }
        }
        if (released) {
            broadcastToPicture(pictureId, PictureEditResponseMessage.exitEdit(userService.getUserVO(user),
                    String.format("用户 %s 退出编辑图片", user.getUserName())));
        }
        broadcastToPicture(pictureId, PictureEditResponseMessage.info(userService.getUserVO(user),
                String.format("用户 %s 离开协同编辑", user.getUserName())));
    }

    private void handleEnterEdit(WebSocketSession session) throws IOException {
        User user = getSessionUser(session);
        Long pictureId = getPictureId(session);
        Long editingUserId = pictureEditingUsers.putIfAbsent(pictureId, user.getId());
        if (editingUserId == null || editingUserId.equals(user.getId())) {
            broadcastToPicture(pictureId, PictureEditResponseMessage.enterEdit(userService.getUserVO(user),
                    String.format("用户 %s 开始编辑图片", user.getUserName())));
            return;
        }
        User editingUser = userService.getById(editingUserId);
        String userName = editingUser != null ? editingUser.getUserName() : "其他成员";
        sendMessage(session, PictureEditResponseMessage.error(String.format("当前由 %s 正在编辑，请稍后再试", userName)));
    }

    private void handleEditAction(WebSocketSession session, PictureEditRequestMessage requestMessage) throws IOException {
        User user = getSessionUser(session);
        Long pictureId = getPictureId(session);
        Long editingUserId = pictureEditingUsers.get(pictureId);
        if (editingUserId == null || !editingUserId.equals(user.getId())) {
            sendMessage(session, PictureEditResponseMessage.error("当前未进入编辑状态，无法同步编辑操作"));
            return;
        }
        PictureEditActionEnum actionEnum = PictureEditActionEnum.getEnumByValue(requestMessage.getEditAction());
        if (actionEnum == null) {
            sendMessage(session, PictureEditResponseMessage.error("无效的编辑操作"));
            return;
        }
        broadcastToPicture(pictureId, PictureEditResponseMessage.editAction(userService.getUserVO(user),
                String.format("%s 执行了%s", user.getUserName(), actionEnum.getText()),
                actionEnum.getValue()), session);
    }

    private void handleExitEdit(WebSocketSession session) throws IOException {
        User user = getSessionUser(session);
        Long pictureId = getPictureId(session);
        if (releaseEditingIfNecessary(user, pictureId)) {
            broadcastToPicture(pictureId, PictureEditResponseMessage.exitEdit(userService.getUserVO(user),
                    String.format("用户 %s 退出编辑图片", user.getUserName())));
            return;
        }
        sendMessage(session, PictureEditResponseMessage.error("当前用户不在编辑状态"));
    }

    private boolean releaseEditingIfNecessary(User user, Long pictureId) {
        if (user == null || pictureId == null) {
            return false;
        }
        Long editingUserId = pictureEditingUsers.get(pictureId);
        if (editingUserId != null && editingUserId.equals(user.getId())) {
            pictureEditingUsers.remove(pictureId);
            return true;
        }
        return false;
    }

    private void notifyCurrentEditor(WebSocketSession session, Long pictureId) throws IOException {
        Long editingUserId = pictureEditingUsers.get(pictureId);
        if (editingUserId == null) {
            return;
        }
        User editingUser = userService.getById(editingUserId);
        if (editingUser == null) {
            pictureEditingUsers.remove(pictureId);
            return;
        }
        sendMessage(session, PictureEditResponseMessage.enterEdit(userService.getUserVO(editingUser),
                String.format("用户 %s 正在编辑当前图片", editingUser.getUserName())));
    }

    private void broadcastToPicture(Long pictureId, PictureEditResponseMessage responseMessage,
                                    WebSocketSession excludeSession) throws IOException {
        Set<WebSocketSession> sessions = pictureSessions.get(pictureId);
        if (CollUtil.isEmpty(sessions)) {
            return;
        }
        String payload = objectMapper.writeValueAsString(responseMessage);
        TextMessage textMessage = new TextMessage(payload);
        for (WebSocketSession session : sessions) {
            if (excludeSession != null && excludeSession.equals(session)) {
                continue;
            }
            if (session.isOpen()) {
                session.sendMessage(textMessage);
            }
        }
    }

    private void broadcastToPicture(Long pictureId, PictureEditResponseMessage responseMessage) throws IOException {
        broadcastToPicture(pictureId, responseMessage, null);
    }

    private void sendMessage(WebSocketSession session, PictureEditResponseMessage responseMessage) throws IOException {
        if (!session.isOpen()) {
            return;
        }
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(responseMessage)));
    }

    private User getSessionUser(WebSocketSession session) {
        return (User) session.getAttributes().get("user");
    }

    private Long getPictureId(WebSocketSession session) {
        return (Long) session.getAttributes().get("pictureId");
    }

    private ObjectMapper buildObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        SimpleModule module = new SimpleModule();
        module.addSerializer(Long.class, ToStringSerializer.instance);
        module.addSerializer(Long.TYPE, ToStringSerializer.instance);
        mapper.registerModule(module);
        return mapper;
    }
}
