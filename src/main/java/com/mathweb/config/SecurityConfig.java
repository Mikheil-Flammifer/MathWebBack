package com.mathweb.config;

import com.mathweb.security.AccessDeniedHandlerImpl;
import com.mathweb.security.AuthEntryPoint;
import com.mathweb.security.CsrfHeaderFilter;
import com.mathweb.security.JwtAuthenticationFilter;
import com.mathweb.security.UserDetailsServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final UserDetailsServiceImpl userDetailsService;
    private final AuthEntryPoint authEntryPoint;
    private final AccessDeniedHandlerImpl accessDeniedHandler;
    private final HostedFrontend hostedFrontend;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter,
            UserDetailsServiceImpl userDetailsService,
            AuthEntryPoint authEntryPoint,
            AccessDeniedHandlerImpl accessDeniedHandler,
            HostedFrontend hostedFrontend
    ) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.userDetailsService = userDetailsService;
        this.authEntryPoint = authEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
        this.hostedFrontend = hostedFrontend;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            CorsConfigurationSource corsConfigurationSource
    ) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .headers(headers -> headers.addHeaderWriter((request, response) -> {
                    if (hostedFrontend.isFrontendRequest(request)) {
                        response.setHeader("Content-Security-Policy",
                                "base-uri 'self'; object-src 'none'; frame-ancestors 'none'");
                        response.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");
                        response.setHeader("Strict-Transport-Security", "max-age=31536000");
                    }
                }))
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )
                .authorizeHttpRequests(auth -> auth

                        .requestMatchers("/uploads/videos/**").denyAll()
                        .requestMatchers(hostedFrontend::isFrontendRequest).permitAll()

                        // Prometheus runs only on the private Docker network.
                        // Nginx must never route /actuator publicly.
                        .requestMatchers(
                                "/actuator/health/**",
                                "/actuator/prometheus",
                                "/api/auth/**",
                                "/uploads/images/**",
                                "/api/paddle/webhook",
                                "/api/plans"
                        ).permitAll()

                        .requestMatchers("/api/admin/**").hasRole("ADMIN")

                        .requestMatchers(HttpMethod.POST,
                                "/api/videos/**")
                        .hasAnyRole("ADMIN", "TEACHER")

                        .requestMatchers(HttpMethod.PUT,
                                "/api/videos/**")
                        .hasAnyRole("ADMIN", "TEACHER")

                        .requestMatchers(HttpMethod.DELETE,
                                "/api/videos/**")
                        .hasAnyRole("ADMIN", "TEACHER")

                        .requestMatchers(HttpMethod.POST,
                                "/api/quests/**")
                        .hasAnyRole("ADMIN", "TEACHER")

                        .requestMatchers(HttpMethod.PUT,
                                "/api/quests/**")
                        .hasAnyRole("ADMIN", "TEACHER")

                        .requestMatchers(HttpMethod.DELETE,
                                "/api/quests/**")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.POST,
                                "/api/problems/submit")
                        .authenticated()

                        .requestMatchers(HttpMethod.POST,
                                "/api/problems/*/hint")
                        .authenticated()

                        .requestMatchers(HttpMethod.POST,
                                "/api/problems/*/give-up")
                        .authenticated()

                        .requestMatchers(HttpMethod.POST,
                                "/api/problems/**")
                        .hasAnyRole("ADMIN", "TEACHER")

                        .requestMatchers(HttpMethod.PUT,
                                "/api/problems/**")
                        .hasAnyRole("ADMIN", "TEACHER")

                        .requestMatchers(HttpMethod.DELETE,
                                "/api/problems/*/image/*")
                        .hasAnyRole("ADMIN", "TEACHER")

                        .requestMatchers(HttpMethod.DELETE,
                                "/api/problems/**")
                        .hasRole("ADMIN")

                        .anyRequest().authenticated()
                )
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                )
                .addFilterBefore(
                        new CsrfHeaderFilter(),
                        JwtAuthenticationFilter.class
                );

        return http.build();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());

        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config
    ) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
