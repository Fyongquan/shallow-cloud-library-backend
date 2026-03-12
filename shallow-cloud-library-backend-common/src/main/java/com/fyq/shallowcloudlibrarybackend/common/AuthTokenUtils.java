package com.fyq.shallowcloudlibrarybackend.common;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.Date;

public final class AuthTokenUtils {

    private static final String CLAIM_USER_ID = "userId";
    private static final String CLAIM_USER_ACCOUNT = "userAccount";
    private static final String CLAIM_USER_ROLE = "userRole";

    private AuthTokenUtils() {
    }

    public static String createToken(AuthTokenPayload payload, String secret, long expireSeconds) {
        Instant now = Instant.now();
        return JWT.create()
                .withSubject(String.valueOf(payload.userId()))
                .withClaim(CLAIM_USER_ID, payload.userId())
                .withClaim(CLAIM_USER_ACCOUNT, payload.userAccount())
                .withClaim(CLAIM_USER_ROLE, payload.userRole())
                .withIssuedAt(Date.from(now))
                .withExpiresAt(Date.from(now.plusSeconds(expireSeconds)))
                .sign(Algorithm.HMAC256(secret));
    }

    public static AuthTokenPayload parseToken(String token, String secret) {
        if (!StringUtils.hasText(token)) {
            throw new IllegalArgumentException("token is blank");
        }
        DecodedJWT decodedJWT = JWT.require(Algorithm.HMAC256(secret)).build().verify(token);
        Long userId = decodedJWT.getClaim(CLAIM_USER_ID).asLong();
        if (userId == null && StringUtils.hasText(decodedJWT.getSubject())) {
            userId = Long.parseLong(decodedJWT.getSubject());
        }
        return new AuthTokenPayload(
                userId,
                decodedJWT.getClaim(CLAIM_USER_ACCOUNT).asString(),
                decodedJWT.getClaim(CLAIM_USER_ROLE).asString()
        );
    }
}
