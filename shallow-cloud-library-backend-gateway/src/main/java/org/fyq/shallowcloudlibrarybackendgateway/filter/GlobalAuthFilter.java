package org.fyq.shallowcloudlibrarybackendgateway.filter;

import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.constant.UserConstant;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebSession;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;

@Component
public class GlobalAuthFilter implements GlobalFilter, Ordered {

    private static final String[] WHITE_LIST = {
            "/api/user/login",
            "/api/user/register",
            "/api/user/logout",
            "/api/user/get/login",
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
        return exchange.getSession().flatMap(session -> {
            User loginUser = resolveLoginUser(session);
            if (loginUser == null || loginUser.getId() == null) {
                // Gateway 使用的是响应式 Session，业务服务使用的是 Servlet Session。
                // 本地联调时两边不一定能从 Redis 反序列化成同一种会话对象，这里允许请求继续下发，
                // 由下游服务通过共享 Session 或网关注入的请求头完成最终鉴权。
                return chain.filter(exchange);
            }
            ServerHttpRequest mutateRequest = request.mutate()
                    .header("userId", String.valueOf(loginUser.getId()))
                    .header("userAccount", defaultString(loginUser.getUserAccount()))
                    .header("userRole", defaultString(loginUser.getUserRole()))
                    .build();
            return chain.filter(exchange.mutate().request(mutateRequest).build());
        });
    }

    private boolean isWhiteListPath(String path) {
        for (String whitePath : WHITE_LIST) {
            if (antPathMatcher.match(whitePath, path)) {
                return true;
            }
        }
        return false;
    }

    private User resolveLoginUser(WebSession session) {
        Object loginUserObj = session.getAttribute(UserConstant.USER_LOGIN_STATE);
        if (loginUserObj instanceof User user) {
            return user;
        }
        if (loginUserObj instanceof Map<?, ?> userMap) {
            User user = new User();
            user.setId(parseLong(userMap.get("id")));
            user.setUserAccount(parseString(userMap.get("userAccount")));
            user.setUserRole(parseString(userMap.get("userRole")));
            return user;
        }
        return null;
    }

    private Long parseLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String parseString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private String defaultString(String value) {
        return StringUtils.hasText(value) ? value : "";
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
