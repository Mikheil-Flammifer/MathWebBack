package com.mathweb.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Authenticates the Worker before accepting its asserted visitor address. */
@Component
@ConditionalOnProperty(name = "app.worker-origin.enabled", havingValue = "true")
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class WorkerOriginFilter extends OncePerRequestFilter {
    private static final String SECRET_HEADER = "X-Mathable-Origin-Secret";
    private static final String IP_HEADER = "X-Mathable-Client-IP";
    private final byte[] secret;

    public WorkerOriginFilter(@Value("${app.worker-origin.secret:}") String secret,
                              @Value("${server.request.header.forwarded.strategy:${server.forward-headers-strategy:none}}")
                              String forwardedStrategy) {
        if (!secret.matches("[0-9a-f]{64}")) {
            throw new IllegalStateException("Worker origin secret must be 64 lowercase hexadecimal characters");
        }
        if (!"none".equalsIgnoreCase(forwardedStrategy)) {
            throw new IllegalStateException("Worker origin mode requires server.request.header.forwarded.strategy=none");
        }
        this.secret = secret.getBytes(StandardCharsets.US_ASCII);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return ("POST".equals(request.getMethod()) && "/api/paddle/webhook".equals(path))
                || ("GET".equals(request.getMethod()) && ("/actuator/health".equals(path)
                || "/actuator/health/liveness".equals(path) || "/actuator/health/readiness".equals(path)));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String supplied = request.getHeader(SECRET_HEADER);
        String ip = request.getHeader(IP_HEADER);
        if (supplied == null || !MessageDigest.isEqual(secret, supplied.getBytes(StandardCharsets.UTF_8))
                || !isIpLiteral(ip)) {
            // Return directly so a secured error dispatch cannot replace the origin rejection.
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        chain.doFilter(new HttpServletRequestWrapper(request) {
            @Override public String getRemoteAddr() { return ip; }
            @Override public String getRemoteHost() { return ip; }
        }, response);
    }

    private static boolean isIpLiteral(String value) {
        if (value == null || value.length() > 45 || !value.matches("[0-9a-fA-F:.]+")
                || (!value.contains(":") && !value.matches("[0-9.]+"))
                || (!value.contains(".") && !value.contains(":"))) return false;
        try {
            InetAddress.getByName(value);
            return true;
        } catch (UnknownHostException e) {
            return false;
        }
    }
}
