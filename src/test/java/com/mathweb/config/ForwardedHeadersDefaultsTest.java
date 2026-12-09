package com.mathweb.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import org.springframework.mock.env.MockEnvironment;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ForwardedHeadersDefaultsTest {

    private final ForwardedHeadersDefaults defaults = new ForwardedHeadersDefaults();
    private final MockEnvironment environment = new MockEnvironment();

    @Test
    void productionUsesFrameworkByDefault() {
        environment.setActiveProfiles("prod");

        defaults.postProcessEnvironment(environment, null);

        assertThat(environment.getProperty("server.request.header.forwarded.strategy")).isEqualTo("framework");
    }

    @ParameterizedTest
    @CsvSource({
            "SERVER_FORWARD_HEADERS_STRATEGY, server.forward-headers-strategy, server.request.header.forwarded.strategy",
            "SERVER_REQUEST_HEADER_FORWARDED_STRATEGY, server.request.header.forwarded.strategy, server.forward-headers-strategy"
    })
    void explicitProductionStrategyKeepsOnlyTheConfiguredProperty(String variable, String configured, String other) {
        environment.setActiveProfiles("prod");
        environment.getPropertySources().addFirst(new SystemEnvironmentPropertySource("deployment",
                Map.of(variable, "none")));

        defaults.postProcessEnvironment(environment, null);

        assertThat(environment.getProperty(configured)).isEqualTo("none");
        assertThat(environment.containsProperty(other)).isFalse();
    }

    @Test
    void leavesOtherProfilesToBoot() {
        environment.setActiveProfiles("test");

        defaults.postProcessEnvironment(environment, null);

        assertThat(environment.containsProperty("server.request.header.forwarded.strategy")).isFalse();
    }
}
