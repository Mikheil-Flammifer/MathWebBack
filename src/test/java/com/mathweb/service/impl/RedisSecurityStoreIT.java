package com.mathweb.service.impl;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class RedisSecurityStoreIT {
    @Test
    void instancesShareRateCountersAndExpiringRevocations() {
        try (var redis = new GenericContainer<>("redis:7.4-alpine").withExposedPorts(6379)) {
            redis.start();
            verifySharedState(redis);
        }
    }

    private void verifySharedState(GenericContainer<?> redis) {
        var connection = new LettuceConnectionFactory(new RedisStandaloneConfiguration(
                redis.getHost(), redis.getMappedPort(6379)));
        connection.afterPropertiesSet();
        try {
            var template = new StringRedisTemplate(connection);
            var first = new RedisSecurityStore(template, "security:test:", "redis://localhost");
            var second = new RedisSecurityStore(new StringRedisTemplate(connection), "security:test:", "redis://localhost");

            assertThat(first.consume("login:ip", "subject", 90).attemptCount()).isEqualTo(1);
            var next = second.consume("login:ip", "subject", 120);
            assertThat(next.attemptCount()).isEqualTo(2);
            assertThat(next.retryAfterSeconds()).isBetween(1L, 90L);
            first.reset("login:ip", "subject");
            assertThat(second.consume("login:ip", "subject", 90).attemptCount()).isEqualTo(1);

            first.revoke("token", Duration.ofSeconds(30));
            assertThat(second.isRevoked("token")).isTrue();
            assertThat(template.getExpire("security:test:revoked:token", TimeUnit.SECONDS)).isBetween(1L, 30L);
            assertThat(second.isRevoked("another-token")).isFalse();
        } finally {
            connection.destroy();
        }
    }
}
