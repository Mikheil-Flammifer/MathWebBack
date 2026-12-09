package com.mathweb.service.impl;

import com.mathweb.exception.SecurityStateUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;

@Component
@ConditionalOnProperty(name = "app.security-state.redis-enabled", havingValue = "true")
class RedisSecurityStore {
    private static final RedisScript<List> CONSUME = RedisScript.of("""
            local attempts = redis.call('INCR', KEYS[1])
            if attempts == 1 then redis.call('EXPIRE', KEYS[1], ARGV[1]) end
            return {attempts, redis.call('TTL', KEYS[1])}
            """, List.class);

    private final StringRedisTemplate redis;
    private final String prefix;

    RedisSecurityStore(StringRedisTemplate redis,
                       @Value("${app.security-state.redis-prefix}") String prefix,
                       @Value("${spring.data.redis.url:}") String url) {
        if (prefix.isBlank() || (!url.startsWith("redis://") && !url.startsWith("rediss://"))) {
            throw new IllegalStateException("Redis security state requires SPRING_DATA_REDIS_URL and a nonempty prefix");
        }
        this.redis = redis;
        this.prefix = prefix;
    }

    RateWindow consume(String scope, String subjectHash, int windowSeconds) {
        List<?> result = call(() -> redis.execute(CONSUME, List.of(rateKey(scope, subjectHash)),
                Integer.toString(windowSeconds)));
        if (result == null || result.size() != 2) throw new SecurityStateUnavailableException();
        return new RateWindow((Long) result.get(0), Math.max(1, (Long) result.get(1)));
    }

    void reset(String scope, String subjectHash) {
        call(() -> redis.delete(rateKey(scope, subjectHash)));
    }

    void revoke(String jti, Duration remaining) {
        // Round up to preserve revocation until the JWT actually expires.
        call(() -> redis.opsForValue().setIfAbsent(prefix + "revoked:" + jti, "1",
                Duration.ofMillis(remaining.toMillis() + 1)));
    }

    boolean isRevoked(String jti) {
        Boolean present = call(() -> redis.hasKey(prefix + "revoked:" + jti));
        if (present == null) throw new SecurityStateUnavailableException();
        return present;
    }

    boolean reachable() {
        return "PONG".equals(call(() -> redis.execute((RedisCallback<String>) connection ->
                connection.ping())));
    }

    private String rateKey(String scope, String subjectHash) {
        return prefix + "rate:" + scope + ":" + subjectHash;
    }

    private static <T> T call(Supplier<T> operation) {
        try {
            return operation.get();
        } catch (DataAccessException exception) {
            throw new SecurityStateUnavailableException();
        }
    }

    record RateWindow(long attemptCount, long retryAfterSeconds) { }
}
