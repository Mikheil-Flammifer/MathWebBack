package com.mathweb.security;

import com.mathweb.config.HostedFrontend;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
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
    private final URI frontendUrl;
    private final HostedFrontend hostedFrontend;

    public WorkerOriginFilter(@Value("${app.worker-origin.secret:}") String secret,
                              @Value("${server.request.header.forwarded.strategy:${server.forward-headers-strategy:none}}")
                              String forwardedStrategy,
                              @Value("${app.frontend-url:}") String frontendUrl,
                              HostedFrontend hostedFrontend) {
        if (!secret.matches("[0-9a-f]{64}")) {
            throw new IllegalStateException("Worker origin secret must be 64 lowercase hexadecimal characters");
        }
        if (!"none".equalsIgnoreCase(forwardedStrategy)) {
            throw new IllegalStateException("Worker origin mode requires server.request.header.forwarded.strategy=none");
        }
        this.secret = secret.getBytes(StandardCharsets.US_ASCII);
        this.frontendUrl = parseFrontendUrl(frontendUrl);
        this.hostedFrontend = hostedFrontend;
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
        String path = request.getRequestURI();
        if (supplied == null && ip == null && hostedFrontend.matchesHost(request)
                && (hostedFrontend.isFrontendRequest(request) || path.startsWith("/api/")
                    || path.startsWith("/uploads/images/"))) {
            // The normal application security chain applies. Use the socket peer for
            // IP limits until the public ingress supplies a verified client address.
            chain.doFilter(request, response);
            return;
        }

        if (frontendUrl != null && "/".equals(request.getRequestURI())
                && ("GET".equals(request.getMethod()) || "HEAD".equals(request.getMethod()))
                && !frontendUrl.getHost().equalsIgnoreCase(request.getServerName())) {
            response.setStatus(HttpServletResponse.SC_FOUND);
            response.setHeader(HttpHeaders.LOCATION, frontendUrl.toASCIIString());
            response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
            return;
        }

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

    private static URI parseFrontendUrl(String configured) {
        String primary = configured.split(",", 2)[0].trim();
        try {
            URI url = URI.create(primary);
            if (url.getHost() != null && url.getUserInfo() == null
                    && ("https".equalsIgnoreCase(url.getScheme()) || "http".equalsIgnoreCase(url.getScheme()))) {
                return url;
            }
        } catch (IllegalArgumentException ignored) {
            // The origin access rules still apply when the redirect target is invalid.
        }
        return null;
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
