package com.fyq.shallowcloudlibrarybackend.filter;

import com.fyq.shallowcloudlibrarybackend.common.AuthTokenPayload;
import com.fyq.shallowcloudlibrarybackend.common.AuthTokenUtils;
import com.fyq.shallowcloudlibrarybackend.constant.AuthConstant;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtUserContextFilter extends OncePerRequestFilter {

    @Value("${auth.token.secret:${SHALLOW_AUTH_TOKEN_SECRET:shallow-cloud-library-token-secret}}")
    private String tokenSecret;

    @Value("${auth.token.cookie-name:" + AuthConstant.DEFAULT_TOKEN_COOKIE_NAME + "}")
    private String tokenCookieName;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String token = resolveToken(request);
        if (StringUtils.hasText(token)) {
            try {
                AuthTokenPayload authTokenPayload = AuthTokenUtils.parseToken(token, tokenSecret);
                if (authTokenPayload.userId() != null) {
                    request.setAttribute(AuthConstant.USER_ID_ATTRIBUTE, authTokenPayload.userId());
                    request.setAttribute(AuthConstant.USER_ACCOUNT_ATTRIBUTE, authTokenPayload.userAccount());
                    request.setAttribute(AuthConstant.USER_ROLE_ATTRIBUTE, authTokenPayload.userRole());
                }
            } catch (RuntimeException ignored) {
                request.removeAttribute(AuthConstant.USER_ID_ATTRIBUTE);
                request.removeAttribute(AuthConstant.USER_ACCOUNT_ATTRIBUTE);
                request.removeAttribute(AuthConstant.USER_ROLE_ATTRIBUTE);
            }
        }
        filterChain.doFilter(request, response);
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
}
