package com.fyq.shallowcloudlibrarybackend.websocket;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserVO;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ?????? WebSocket ???
 */
@Slf4j
@Component
public class PictureEditHandler extends TextWebSocketHandler {

    private final UserService userService;

    private final ObjectMapper objectMapper;

    /**
     * key: pictureId, value: ?????????? id
     */
    private final Map<Long, Long> pictureEditingUsers = new ConcurrentHashMap<>();

    /**
     * key: pictureId, value: ???????????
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
        if (user == null || pictureId == null) {
            session.close(CloseStatus.BAD_DATA);
            return;
        }
        pictureSessions.computeIfAbsent(pictureId, key -> ConcurrentHashMap.newKeySet()).add(session);
        broadcastToPicture(pictureId, PictureEditResponseMessage.info(
                userService.getUserVO(user),
                String.format("?? %s ??????", user.getUserName())
        ));
        syncPictureStatus(pictureId);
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
        sendMessage(session, PictureEditResponseMessage.error("??????????"));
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
            }
        }
        if (released && user != null) {
            broadcastToPicture(pictureId, PictureEditResponseMessage.exitEdit(
                    userService.getUserVO(user),
                    String.format("?? %s ??????", user.getUserName())
            ));
        }
        if (user != null) {
            broadcastToPicture(pictureId, PictureEditResponseMessage.info(
                    userService.getUserVO(user),
                    String.format("?? %s ??????", user.getUserName())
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
                    userService.getUserVO(user),
                    String.format("?? %s ??????", user.getUserName())
            ));
            syncPictureStatus(pictureId);
            return;
        }
        User editingUser = userService.getById(editingUserId);
        String userName = editingUser != null ? editingUser.getUserName() : "????";
        sendMessage(session, PictureEditResponseMessage.error(String.format("??? %s ??????????", userName)));
        sendPictureStatus(session, pictureId);
    }

    private void handleEditAction(WebSocketSession session, PictureEditRequestMessage requestMessage) throws IOException {
        User user = getSessionUser(session);
        Long pictureId = getPictureId(session);
        Long editingUserId = pictureEditingUsers.get(pictureId);
        if (editingUserId == null || !editingUserId.equals(user.getId())) {
            sendMessage(session, PictureEditResponseMessage.error("??????????????????"));
            sendPictureStatus(session, pictureId);
            return;
        }
        PictureEditActionEnum actionEnum = PictureEditActionEnum.getEnumByValue(requestMessage.getEditAction());
        if (actionEnum == null) {
            sendMessage(session, PictureEditResponseMessage.error("???????"));
            return;
        }
        broadcastToPicture(
                pictureId,
                PictureEditResponseMessage.editAction(
                        userService.getUserVO(user),
                        String.format("%s ?? %s", user.getUserName(), actionEnum.getText()),
                        actionEnum.getValue()
                ),
                session
        );
    }

    private void handleExitEdit(WebSocketSession session) throws IOException {
        User user = getSessionUser(session);
        Long pictureId = getPictureId(session);
        if (releaseEditingIfNecessary(user, pictureId)) {
            broadcastToPicture(pictureId, PictureEditResponseMessage.exitEdit(
                    userService.getUserVO(user),
                    String.format("?? %s ??????", user.getUserName())
            ));
            syncPictureStatus(pictureId);
            return;
        }
        sendMessage(session, PictureEditResponseMessage.error("??????????"));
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
            UserVO userVO = userService.getUserVO(user);
            userMap.put(String.valueOf(userVO.getId()), userVO);
        }
        return new ArrayList<>(userMap.values());
    }

    private UserVO getEditingUserVO(Long pictureId) {
        Long editingUserId = pictureEditingUsers.get(pictureId);
        if (editingUserId == null) {
            return null;
        }
        User editingUser = userService.getById(editingUserId);
        if (editingUser == null) {
            pictureEditingUsers.remove(pictureId);
            return null;
        }
        return userService.getUserVO(editingUser);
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
