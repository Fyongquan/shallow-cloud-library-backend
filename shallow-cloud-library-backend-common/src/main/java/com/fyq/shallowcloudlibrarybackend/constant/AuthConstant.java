package com.fyq.shallowcloudlibrarybackend.constant;

public interface AuthConstant {

    String AUTHORIZATION_HEADER = "Authorization";

    String BEARER_PREFIX = "Bearer ";

    String USER_ID_HEADER = "X-Auth-User-Id";

    String USER_ACCOUNT_HEADER = "X-Auth-User-Account";

    String USER_ROLE_HEADER = "X-Auth-User-Role";

    String USER_ID_ATTRIBUTE = "auth.userId";

    String USER_ACCOUNT_ATTRIBUTE = "auth.userAccount";

    String USER_ROLE_ATTRIBUTE = "auth.userRole";

    String DEFAULT_TOKEN_COOKIE_NAME = "shallow_auth_token";
}
