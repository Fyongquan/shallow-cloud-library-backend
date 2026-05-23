package com.fyq.shallowcloudlibrarybackend.websocket;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserVO;
import com.fyq.shallowcloudlibrarybackend.websocket.model.PictureEditActionEnum;
import com.fyq.shallowcloudlibrarybackend.websocket.model.PictureEditMessageTypeEnum;
import com.fyq.shallowcloudlibrarybackend.websocket.model.PictureEditRequestMessage;
import com.fyq.shallowcloudlibrarybackend.websocket.model.PictureEditResponseMessage;
import lombok.extern.slf4j.Slf4j;
import org.fyq.shallowcloudlibrarybackendserviceclient.service.UserFeignClient;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 图片编辑 WebSocket 处理器
 */
@Slf4j
@Component
public class PictureEditHandler extends TextWebSocketHandler {

    private static final int MAX_IMAGE_DATA_LENGTH = 8 * 1024 * 1024;

    private final UserFeignClient userFeignClient;

    private final ObjectMapper objectMapper;

    /**
     * key: pictureId, value: 当前正在编辑图片的用户 id
     */
    private final Map<Long, Long> pictureEditingUsers = new ConcurrentHashMap<>();

    /**
     * key: pictureId, value: 当前图片关联的在线会话
     */
    private final Map<Long, Set<WebSocketSession>> pictureSessions = new ConcurrentHashMap<>();

    /**
     * key: pictureId, value: latest unsaved edited image data URL.
     */
    private final Map<Long, String> pictureEditingImages = new ConcurrentHashMap<>();

    public PictureEditHandler(UserFeignClient userFeignClient) {
        this.userFeignClient = userFeignClient;
        this.objectMapper = buildObjectMapper();
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        User user = getSessionUser(session);
        Long pictureId = getPictureId(session);
        if (user == null || pictureId == null) {
            session.close(CloseStatus.BAD_DATA);
            return;
        }
        user = resolveSessionUser(session, user);
        pictureSessions.computeIfAbsent(pictureId, key -> ConcurrentHashMap.newKeySet()).add(session);
        broadcastToPicture(pictureId, PictureEditResponseMessage.info(
                userFeignClient.getUserVO(user),
                String.format("%s 加入了协同编辑", getDisplayName(user))
        ));
        syncPictureStatus(pictureId);
        sendLatestEditingImage(session, pictureId);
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
        if (PictureEditMessageTypeEnum.SYNC_IMAGE.getValue().equals(type)) {
            handleSyncImage(session, requestMessage);
            return;
        }
        if (PictureEditMessageTypeEnum.EXIT_EDIT.getValue().equals(type)) {
            handleExitEdit(session);
            return;
        }
        sendMessage(session, PictureEditResponseMessage.error("无法识别的协同编辑消息类型"));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        User user = getSessionUser(session);
        Long pictureId = getPictureId(session);
        if (pictureId == null) {
            return;
        }
        boolean released = releaseEditingIfNecessary(user, pictureId);
        Set<WebSocketSession> sessions = pictureSessions.get(pictureId);
        if (CollUtil.isNotEmpty(sessions)) {
            sessions.remove(session);
            if (sessions.isEmpty()) {
                pictureSessions.remove(pictureId);
                pictureEditingUsers.remove(pictureId);
                pictureEditingImages.remove(pictureId);
            }
        }
        if (released && user != null) {
            broadcastToPicture(pictureId, PictureEditResponseMessage.exitEdit(
                    userFeignClient.getUserVO(user),
                    String.format("%s 已退出当前图片编辑", getDisplayName(user))
            ));
        }
        if (user != null) {
            broadcastToPicture(pictureId, PictureEditResponseMessage.info(
                    userFeignClient.getUserVO(user),
                    String.format("%s 离开了协同编辑", getDisplayName(user))
            ));
        }
        syncPictureStatus(pictureId);
    }

    private void handleEnterEdit(WebSocketSession session) throws IOException {
        User user = getSessionUser(session);
        Long pictureId = getPictureId(session);
        Long editingUserId = pictureEditingUsers.putIfAbsent(pictureId, user.getId());
        if (editingUserId == null || editingUserId.equals(user.getId())) {
            broadcastToPicture(pictureId, PictureEditResponseMessage.enterEdit(
                    userFeignClient.getUserVO(user),
                    String.format("%s 开始编辑当前图片", getDisplayName(user))
            ));
            syncPictureStatus(pictureId);
            return;
        }
        User editingUser = userFeignClient.getById(editingUserId);
        String userName = editingUser != null ? getDisplayName(editingUser) : "其他成员";
        sendMessage(session, PictureEditResponseMessage.error(String.format("%s 正在编辑当前图片，请稍后再试", userName)));
        sendPictureStatus(session, pictureId);
    }

    private void handleEditAction(WebSocketSession session, PictureEditRequestMessage requestMessage) throws IOException {
        User user = getSessionUser(session);
        Long pictureId = getPictureId(session);
        Long editingUserId = pictureEditingUsers.get(pictureId);
        if (editingUserId == null || !editingUserId.equals(user.getId())) {
            sendMessage(session, PictureEditResponseMessage.error("你还没有获得当前图片的编辑权"));
            sendPictureStatus(session, pictureId);
            return;
        }
        PictureEditActionEnum actionEnum = PictureEditActionEnum.getEnumByValue(requestMessage.getEditAction());
        if (actionEnum == null) {
            sendMessage(session, PictureEditResponseMessage.error("无法识别的编辑操作"));
            return;
        }
        broadcastToPicture(
                pictureId,
                PictureEditResponseMessage.editAction(
                        userFeignClient.getUserVO(user),
                        String.format("%s %s", getDisplayName(user), actionEnum.getText()),
                        actionEnum.getValue()
                ),
                session
        );
    }

    private void handleSyncImage(WebSocketSession session, PictureEditRequestMessage requestMessage) throws IOException {
        User user = getSessionUser(session);
        Long pictureId = getPictureId(session);
        if (user == null || pictureId == null) {
            return;
        }
        Long editingUserId = pictureEditingUsers.get(pictureId);
        if (editingUserId == null || !editingUserId.equals(user.getId())) {
            sendMessage(session, PictureEditResponseMessage.error("\u4f60\u8fd8\u6ca1\u6709\u83b7\u5f97\u5f53\u524d\u56fe\u7247\u7684\u7f16\u8f91\u6743"));
            sendPictureStatus(session, pictureId);
            return;
        }
        String imageData = requestMessage.getImageData();
        if (StrUtil.isBlank(imageData)) {
            return;
        }
        if (!imageData.startsWith("data:image/")) {
            sendMessage(session, PictureEditResponseMessage.error("\u65e0\u6548\u7684\u56fe\u7247\u540c\u6b65\u6570\u636e"));
            return;
        }
        if (imageData.length() > MAX_IMAGE_DATA_LENGTH) {
            sendMessage(session, PictureEditResponseMessage.error("\u56fe\u7247\u540c\u6b65\u6570\u636e\u8fc7\u5927\uff0c\u8bf7\u5148\u4fdd\u5b58\u6216\u51cf\u5c0f\u88c1\u526a\u8303\u56f4"));
            return;
        }
        pictureEditingImages.put(pictureId, imageData);
        broadcastToPicture(
                pictureId,
                PictureEditResponseMessage.syncImage(userFeignClient.getUserVO(user), imageData),
                session
        );
    }

    private void handleExitEdit(WebSocketSession session) throws IOException {
        User user = getSessionUser(session);
        Long pictureId = getPictureId(session);
        if (releaseEditingIfNecessary(user, pictureId)) {
            broadcastToPicture(pictureId, PictureEditResponseMessage.exitEdit(
                    userFeignClient.getUserVO(user),
                    String.format("%s 已完成编辑并退出当前图片", getDisplayName(user))
            ));
            syncPictureStatus(pictureId);
            return;
        }
        sendMessage(session, PictureEditResponseMessage.error("当前没有可退出的编辑状态"));
        sendPictureStatus(session, pictureId);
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

    private void syncPictureStatus(Long pictureId) throws IOException {
        if (pictureId == null) {
            return;
        }
        List<UserVO> onlineUsers = listOnlineUsers(pictureId);
        UserVO editingUser = getEditingUserVO(pictureId);
        broadcastToPicture(pictureId, PictureEditResponseMessage.syncStatus(onlineUsers, editingUser));
    }

    private void sendPictureStatus(WebSocketSession session, Long pictureId) throws IOException {
        if (pictureId == null) {
            return;
        }
        List<UserVO> onlineUsers = listOnlineUsers(pictureId);
        UserVO editingUser = getEditingUserVO(pictureId);
        sendMessage(session, PictureEditResponseMessage.syncStatus(onlineUsers, editingUser));
    }

    private void sendLatestEditingImage(WebSocketSession session, Long pictureId) throws IOException {
        if (pictureId == null) {
            return;
        }
        String imageData = pictureEditingImages.get(pictureId);
        if (StrUtil.isBlank(imageData)) {
            return;
        }
        sendMessage(session, PictureEditResponseMessage.syncImage(null, imageData));
    }

    private List<UserVO> listOnlineUsers(Long pictureId) {
        Set<WebSocketSession> sessions = pictureSessions.get(pictureId);
        if (CollUtil.isEmpty(sessions)) {
            return new ArrayList<>();
        }
        Map<String, UserVO> userMap = new LinkedHashMap<>();
        for (WebSocketSession webSocketSession : sessions) {
            User user = getSessionUser(webSocketSession);
            if (user == null) {
                continue;
            }
            UserVO userVO = userFeignClient.getUserVO(user);
            userMap.put(String.valueOf(userVO.getId()), userVO);
        }
        return new ArrayList<>(userMap.values());
    }

    private UserVO getEditingUserVO(Long pictureId) {
        Long editingUserId = pictureEditingUsers.get(pictureId);
        if (editingUserId == null) {
            return null;
        }
        User editingUser = userFeignClient.getById(editingUserId);
        if (editingUser == null) {
            pictureEditingUsers.remove(pictureId);
            return null;
        }
        return userFeignClient.getUserVO(editingUser);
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

    private User resolveSessionUser(WebSocketSession session, User sessionUser) {
        if (sessionUser == null || sessionUser.getId() == null) {
            return sessionUser;
        }
        try {
            User fullUser = userFeignClient.getById(sessionUser.getId());
            if (fullUser != null) {
                session.getAttributes().put("user", fullUser);
                return fullUser;
            }
        } catch (RuntimeException e) {
            log.warn("Failed to fetch websocket user profile: userId={}", sessionUser.getId(), e);
        }
        return sessionUser;
    }

    private String getDisplayName(User user) {
        if (user == null) {
            return "unknown";
        }
        if (StrUtil.isNotBlank(user.getUserName())) {
            return user.getUserName();
        }
        if (StrUtil.isNotBlank(user.getUserAccount())) {
            return user.getUserAccount();
        }
        if (user.getId() != null) {
            return "user-" + user.getId();
        }
        return "unknown";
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
