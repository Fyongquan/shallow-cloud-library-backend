package org.fyq.shallowcloudlibrarybackendgateway.filter;

import com.fyq.shallowcloudlibrarybackend.common.AuthTokenPayload;
import com.fyq.shallowcloudlibrarybackend.common.AuthTokenUtils;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.constant.AuthConstant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.http.HttpCookie;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

@Component
public class GlobalAuthFilter implements GlobalFilter, Ordered {

    private static final String[] WHITE_LIST = {
            "/api/user/login",
            "/api/user/register",
            "/api/user/logout",
            "/api/doc.html",
            "/api/v3/api-docs",
            "/api/v2/api-docs",
            "/api/swagger-resources/**",
            "/api/swagger-ui.html",
            "/api/webjars/**",
            "/api/picture/tag_category",
            "/api/picture/list/page/vo",
            "/api/picture/get/vo",
            "/api/space/list/level"
    };

    @Value("${auth.token.secret:${SHALLOW_AUTH_TOKEN_SECRET:shallow-cloud-library-token-secret}}")
    private String tokenSecret;

    @Value("${auth.token.cookie-name:" + AuthConstant.DEFAULT_TOKEN_COOKIE_NAME + "}")
    private String tokenCookieName;

    private final AntPathMatcher antPathMatcher = new AntPathMatcher();

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        if (antPathMatcher.match("/api/**/inner/**", path)) {
            return handleNoAuth(exchange.getResponse(), HttpStatus.FORBIDDEN, ErrorCode.NO_AUTH_ERROR);
        }
        if (isWhiteListPath(path)
                || HttpMethod.OPTIONS.matches(Objects.requireNonNull(request.getMethod()).name())
                || path.startsWith("/api/ws/")) {
            return chain.filter(exchange);
        }
        String token = resolveToken(request);
        if (!StringUtils.hasText(token)) {
            return handleNoAuth(exchange.getResponse(), HttpStatus.UNAUTHORIZED, ErrorCode.NOT_LOGIN_ERROR);
        }
        try {
            AuthTokenPayload authTokenPayload = AuthTokenUtils.parseToken(token, tokenSecret);
            if (authTokenPayload.userId() == null) {
                return handleNoAuth(exchange.getResponse(), HttpStatus.UNAUTHORIZED, ErrorCode.NOT_LOGIN_ERROR);
            }
            return chain.filter(exchange);
        } catch (Exception e) {
            return handleNoAuth(exchange.getResponse(), HttpStatus.UNAUTHORIZED, ErrorCode.NOT_LOGIN_ERROR);
        }
    }

    private boolean isWhiteListPath(String path) {
        for (String whitePath : WHITE_LIST) {
            if (antPathMatcher.match(whitePath, path)) {
                return true;
            }
        }
        return false;
    }

    private String resolveToken(ServerHttpRequest request) {
        String authorization = request.getHeaders().getFirst(AuthConstant.AUTHORIZATION_HEADER);
        if (StringUtils.hasText(authorization) && authorization.startsWith(AuthConstant.BEARER_PREFIX)) {
            return authorization.substring(AuthConstant.BEARER_PREFIX.length()).trim();
        }
        List<HttpCookie> cookies = request.getCookies().get(tokenCookieName);
        if (cookies == null || cookies.isEmpty()) {
            return null;
        }
        return cookies.get(0).getValue();
    }

    private Mono<Void> handleNoAuth(ServerHttpResponse response, HttpStatus status, ErrorCode errorCode) {
        response.setStatusCode(status);
        response.getHeaders().add("Content-Type", "application/json;charset=UTF-8");
        String json = String.format("{\"code\":%d,\"data\":null,\"message\":\"%s\"}",
                errorCode.getCode(), errorCode.getMessage());
        DataBufferFactory dataBufferFactory = response.bufferFactory();
        DataBuffer dataBuffer = dataBufferFactory.wrap(json.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(dataBuffer));
    }

    @Override
    public int getOrder() {
        return 0;
    }
}
