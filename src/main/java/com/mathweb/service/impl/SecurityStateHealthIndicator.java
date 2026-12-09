package com.mathweb.service.impl;

import com.mathweb.exception.SecurityStateUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component("securityState")
class SecurityStateHealthIndicator implements HealthIndicator {
    private final Optional<RedisSecurityStore> redis;

    SecurityStateHealthIndicator(Optional<RedisSecurityStore> redis,
                                 @Value("${app.security-state.redis-enabled:false}") boolean redisEnabled) {
        if (redisEnabled && redis.isEmpty()) {
            throw new IllegalStateException("Redis security state is enabled without a Redis store");
        }
        this.redis = redis;
    }

    @Override
    public Health health() {
        try {
            return redis.map(RedisSecurityStore::reachable).orElse(true)
                    ? Health.up().build() : Health.down().build();
        } catch (SecurityStateUnavailableException exception) {
            return Health.down().build();
        }
    }
}
