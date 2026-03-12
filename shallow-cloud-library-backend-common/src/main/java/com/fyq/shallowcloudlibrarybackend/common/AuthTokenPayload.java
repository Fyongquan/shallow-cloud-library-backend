package com.fyq.shallowcloudlibrarybackend.common;

public record AuthTokenPayload(Long userId, String userAccount, String userRole) {
}
