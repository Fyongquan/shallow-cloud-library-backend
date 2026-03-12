package com.fyq.shallowcloudlibrarybackend.websocket;

import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.fyq.shallowcloudlibrarybackend.common.AuthTokenPayload;
import com.fyq.shallowcloudlibrarybackend.common.AuthTokenUtils;
import com.fyq.shallowcloudlibrarybackend.constant.AuthConstant;
import com.fyq.shallowcloudlibrarybackend.constant.SpaceUserPermissionConstant;
import com.fyq.shallowcloudlibrarybackend.model.entity.Picture;
import com.fyq.shallowcloudlibrarybackend.model.entity.Space;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.enums.SpaceTypeEnum;
import com.fyq.shallowcloudlibrarybackend.service.PictureService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.fyq.shallowcloudlibrarybackendserviceclient.model.SpacePermissionCheckRequest;
import org.fyq.shallowcloudlibrarybackendserviceclient.service.SpaceFeignClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

@Slf4j
@Component
public class WsHandshakeInterceptor implements HandshakeInterceptor {

    @Value("${auth.token.secret:${SHALLOW_AUTH_TOKEN_SECRET:shallow-cloud-library-token-secret}}")
    private String tokenSecret;

    @Value("${auth.token.cookie-name:" + AuthConstant.DEFAULT_TOKEN_COOKIE_NAME + "}")
    private String tokenCookieName;

    private final PictureService pictureService;

    private final SpaceFeignClient spaceFeignClient;

    public WsHandshakeInterceptor(PictureService pictureService, SpaceFeignClient spaceFeignClient) {
        this.pictureService = pictureService;
        this.spaceFeignClient = spaceFeignClient;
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
            log.warn("WebSocket handshake failed, missing pictureId");
            return false;
        }
        Long pictureId;
        try {
            pictureId = Long.valueOf(pictureIdParam);
        } catch (NumberFormatException e) {
            log.warn("WebSocket handshake failed, invalid pictureId: {}", pictureIdParam);
            return false;
        }
        try {
            User loginUser = getLoginUser(httpServletRequest);
            Picture picture = pictureService.getById(pictureId);
            if (ObjUtil.isEmpty(picture)) {
                log.warn("WebSocket handshake failed, picture not found: {}", pictureId);
                return false;
            }
            Long spaceId = picture.getSpaceId();
            if (spaceId == null) {
                log.warn("WebSocket handshake failed, picture does not belong to a team space: {}", pictureId);
                return false;
            }
            Space space = spaceFeignClient.getById(spaceId);
            if (ObjUtil.isEmpty(space) || !SpaceTypeEnum.TEAM.getValue().equals(space.getSpaceType())) {
                log.warn("WebSocket handshake failed, picture does not belong to a team space: {}", pictureId);
                return false;
            }
            if (!hasSpacePermission(loginUser, spaceId, SpaceUserPermissionConstant.PICTURE_EDIT)) {
                log.warn("WebSocket handshake failed, user has no edit permission: userId={}, pictureId={}", loginUser.getId(), pictureId);
                return false;
            }
            attributes.put("user", loginUser);
            attributes.put("userId", loginUser.getId());
            attributes.put("pictureId", pictureId);
            return true;
        } catch (RuntimeException e) {
            log.warn("WebSocket handshake failed: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler,
                               Exception exception) {
    }

    private User getLoginUser(HttpServletRequest request) {
        String token = resolveToken(request);
        if (!StringUtils.hasText(token)) {
            return null;
        }
        AuthTokenPayload authTokenPayload = AuthTokenUtils.parseToken(token, tokenSecret);
        if (authTokenPayload.userId() == null) {
            return null;
        }
        User loginUser = new User();
        loginUser.setId(authTokenPayload.userId());
        loginUser.setUserAccount(authTokenPayload.userAccount());
        loginUser.setUserRole(authTokenPayload.userRole());
        return loginUser;
    }

    private String resolveToken(HttpServletRequest request) {
        String authorization = request.getHeader(AuthConstant.AUTHORIZATION_HEADER);
        if (StringUtils.hasText(authorization) && authorization.startsWith(AuthConstant.BEARER_PREFIX)) {
            return authorization.substring(AuthConstant.BEARER_PREFIX.length()).trim();
        }
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (tokenCookieName.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private boolean hasSpacePermission(User loginUser, Long spaceId, String permission) {
        SpacePermissionCheckRequest request = new SpacePermissionCheckRequest();
        request.setUserId(loginUser.getId());
        request.setUserRole(loginUser.getUserRole());
        request.setSpaceId(spaceId);
        request.setPermission(permission);
        return Boolean.TRUE.equals(spaceFeignClient.hasPermission(request));
    }
}
