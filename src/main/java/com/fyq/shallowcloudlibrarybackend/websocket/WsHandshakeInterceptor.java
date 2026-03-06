package com.fyq.shallowcloudlibrarybackend.websocket;

import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.fyq.shallowcloudlibrarybackend.constant.SpaceUserPermissionConstant;
import com.fyq.shallowcloudlibrarybackend.model.entity.Picture;
import com.fyq.shallowcloudlibrarybackend.model.entity.Space;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.enums.SpaceTypeEnum;
import com.fyq.shallowcloudlibrarybackend.service.PictureService;
import com.fyq.shallowcloudlibrarybackend.service.SpaceService;
import com.fyq.shallowcloudlibrarybackend.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

/**
 * WebSocket 握手校验
 */
@Slf4j
@Component
public class WsHandshakeInterceptor implements HandshakeInterceptor {

    private final UserService userService;

    private final PictureService pictureService;

    private final SpaceService spaceService;

    public WsHandshakeInterceptor(UserService userService, PictureService pictureService, SpaceService spaceService) {
        this.userService = userService;
        this.pictureService = pictureService;
        this.spaceService = spaceService;
    }

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler,
                                   Map<String, Object> attributes) {
        if (!(request instanceof ServletServerHttpRequest servletRequest)) {
            return false;
        }
        HttpServletRequest httpServletRequest = servletRequest.getServletRequest();
        String pictureIdParam = httpServletRequest.getParameter("pictureId");
        if (StrUtil.isBlank(pictureIdParam)) {
            log.warn("WebSocket 握手失败，缺少 pictureId");
            return false;
        }
        Long pictureId;
        try {
            pictureId = Long.valueOf(pictureIdParam);
        } catch (NumberFormatException e) {
            log.warn("WebSocket 握手失败，pictureId 非法: {}", pictureIdParam);
            return false;
        }
        try {
            User loginUser = userService.getLoginUser(httpServletRequest);
            Picture picture = pictureService.getById(pictureId);
            if (ObjUtil.isEmpty(picture)) {
                log.warn("WebSocket 握手失败，图片不存在: {}", pictureId);
                return false;
            }
            Long spaceId = picture.getSpaceId();
            if (spaceId == null) {
                log.warn("WebSocket 握手失败，图片不属于团队空间: {}", pictureId);
                return false;
            }
            Space space = spaceService.getById(spaceId);
            if (ObjUtil.isEmpty(space) || !SpaceTypeEnum.TEAM.getValue().equals(space.getSpaceType())) {
                log.warn("WebSocket 握手失败，图片不属于团队空间: {}", pictureId);
                return false;
            }
            if (!spaceService.hasPermission(loginUser, space, SpaceUserPermissionConstant.PICTURE_EDIT)) {
                log.warn("WebSocket 握手失败，用户无图片编辑权限: userId={}, pictureId={}", loginUser.getId(), pictureId);
                return false;
            }
            attributes.put("user", loginUser);
            attributes.put("userId", loginUser.getId());
            attributes.put("pictureId", pictureId);
            return true;
        } catch (RuntimeException e) {
            log.warn("WebSocket 握手失败: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler,
                               Exception exception) {
    }
}
