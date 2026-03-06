package com.onecommunity.property.application.service;

import com.onecommunity.property.common.BizException;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.stereotype.Service;

@Service
public class AuthTokenService {

    private static final long ACCESS_EXPIRE_SECONDS = 2 * 60 * 60;
    private static final long REFRESH_EXPIRE_SECONDS = 7 * 24 * 60 * 60;

    private final ConcurrentMap<String, RefreshSession> refreshSessions = new ConcurrentHashMap<>();

    public TokenBundle issue(Long userId, String role) {
        Instant now = Instant.now();
        String accessToken = randomToken();
        String refreshToken = randomToken();
        refreshSessions.put(refreshToken, new RefreshSession(userId, role, now.plusSeconds(REFRESH_EXPIRE_SECONDS)));
        return new TokenBundle(userId, role, accessToken, refreshToken, ACCESS_EXPIRE_SECONDS);
    }

    public TokenBundle refresh(String refreshToken, String expectedRole) {
        RefreshSession session = refreshSessions.get(refreshToken);
        if (session == null) {
            throw new BizException("INVALID_REFRESH_TOKEN", "refresh token is invalid");
        }
        if (session.expireAt().isBefore(Instant.now())) {
            refreshSessions.remove(refreshToken);
            throw new BizException("REFRESH_TOKEN_EXPIRED", "refresh token expired");
        }
        if (expectedRole != null && !expectedRole.equalsIgnoreCase(session.role())) {
            throw new BizException("REFRESH_TOKEN_ROLE_MISMATCH", "refresh token role mismatch");
        }

        String newRefreshToken = randomToken();
        refreshSessions.remove(refreshToken);
        refreshSessions.put(newRefreshToken,
            new RefreshSession(session.userId(), session.role(), Instant.now().plusSeconds(REFRESH_EXPIRE_SECONDS)));

        return new TokenBundle(session.userId(), session.role(), randomToken(), newRefreshToken, ACCESS_EXPIRE_SECONDS);
    }

    public record TokenBundle(Long userId, String role, String token, String refreshToken, long expiresIn) {
    }

    private record RefreshSession(Long userId, String role, Instant expireAt) {
    }

    private static String randomToken() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
