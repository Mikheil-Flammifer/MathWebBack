package com.mathweb.config;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.Profiles;

import java.util.Map;

public class ForwardedHeadersDefaults implements EnvironmentPostProcessor {

    private static final String STRATEGY = "server.request.header.forwarded.strategy";
    private static final String LEGACY_STRATEGY = "server.forward-headers-strategy";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        // Boot rejects the two property names when both are present, even across property sources.
        if (environment.acceptsProfiles(Profiles.of("prod"))
                && !environment.containsProperty(STRATEGY)
                && !environment.containsProperty(LEGACY_STRATEGY)) {
            environment.getPropertySources().addLast(new MapPropertySource(
                    "mathwebForwardedHeadersDefaults", Map.of(STRATEGY, "framework")));
        }
    }
}
