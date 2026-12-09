package com.mathweb.service.impl;

import com.mathweb.entity.RevokedAccessToken;
import com.mathweb.repository.RevokedAccessTokenRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
public class TokenBlacklistService {

    private final RevokedAccessTokenRepository repository;
    private final Optional<RedisSecurityStore> redis;

    public TokenBlacklistService(RevokedAccessTokenRepository repository) {
        this(repository, Optional.empty());
    }

    @Autowired
    TokenBlacklistService(RevokedAccessTokenRepository repository, Optional<RedisSecurityStore> redis) {
        this.repository = repository;
        this.redis = redis;
    }

    public void blacklist(String jti, Instant expiresAt) {
        Instant now = Instant.now();
        if (jti == null || jti.isBlank()
                || expiresAt == null || !expiresAt.isAfter(now)) {
            return;
        }

        if (redis.isPresent()) {
            redis.get().revoke(jti, Duration.between(now, expiresAt));
            return;
        }

        try {
            repository.save(RevokedAccessToken.builder()
                    .jti(jti)
                    .expiresAt(expiresAt)
                    .build());
        } catch (DataIntegrityViolationException ignored) {
            // Logout is idempotent: this token was already revoked.
        }
    }

    public boolean isBlacklisted(String jti) {
        if (jti == null) return false;
        return redis.isPresent() ? redis.get().isRevoked(jti)
                : repository.existsByJtiAndExpiresAtAfter(jti, Instant.now());
    }

    public void removeExpiredTokens() {
        if (redis.isPresent()) return;
        repository.deleteByExpiresAtBefore(Instant.now());
    }
}
