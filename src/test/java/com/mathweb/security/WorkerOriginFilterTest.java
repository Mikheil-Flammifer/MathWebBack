package com.mathweb.security;

import jakarta.servlet.http.HttpServletRequest;
import com.mathweb.service.impl.RateLimitService;
import com.mathweb.util.TokenHashUtil;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.filter.RequestContextFilter;

import java.util.concurrent.atomic.AtomicReference;
import java.util.ArrayList;
import java.util.List;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class WorkerOriginFilterTest {
    private static final String SECRET = "a".repeat(64);
    private final WorkerOriginFilter filter = new WorkerOriginFilter(SECRET, "none");

    @Test
    void rejectsDirectRequestsEvenIfTheyForgeClientIp() throws Exception {
        var request = request("POST", "/api/auth/login");
        request.addHeader("X-Mathable-Client-IP", "198.51.100.1");
        var response = new MockHttpServletResponse();
        filter.doFilter(request, response, (req, res) -> { throw new AssertionError("must reject"); });
        assertThat(response.getStatus()).isEqualTo(403);
    }

    @Test
    void authenticatedAddressIsVisibleToDownstreamAndThreadBoundAuthServices() throws Exception {
        var request = request("POST", "/api/auth/login");
        request.addHeader("X-Mathable-Origin-Secret", SECRET);
        request.addHeader("X-Mathable-Client-IP", "198.51.100.2");
        request.addHeader("X-Forwarded-For", "203.0.113.99");
        var response = new MockHttpServletResponse();
        var seen = new AtomicReference<String>();
        filter.doFilter(request, response, (wrapped, res) -> new RequestContextFilter().doFilter(wrapped, res,
                (downstream, ignored) -> {
                    assertThat(((HttpServletRequest) downstream).getRemoteAddr()).isEqualTo("198.51.100.2");
                    seen.set(((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest().getRemoteAddr());
                }));
        assertThat(seen.get()).isEqualTo("198.51.100.2");
    }

    @Test
    void rejectsInvalidIpAndRequiresSafeConfiguration() throws Exception {
        var request = request("POST", "/api/auth/login");
        request.addHeader("X-Mathable-Origin-Secret", SECRET);
        request.addHeader("X-Mathable-Client-IP", "example.com");
        var response = new MockHttpServletResponse();
        filter.doFilter(request, response, (req, res) -> { throw new AssertionError("must reject"); });
        assertThat(response.getStatus()).isEqualTo(403);
        assertThatThrownBy(() -> new WorkerOriginFilter(SECRET, "framework")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new WorkerOriginFilter("", "none")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void authenticationRateLimitsUseTheVerifiedClientIp() throws Exception {
        List<String> ipSubjects = new ArrayList<>();
        JdbcTemplate jdbc = new JdbcTemplate() {
            @Override public <T> T queryForObject(String sql, RowMapper<T> mapper, Object... args) {
                if (((String) args[0]).endsWith(":ip")) ipSubjects.add((String) args[1]);
                try {
                    ResultSet row = mock(ResultSet.class);
                    when(row.getInt(1)).thenReturn(1);
                    when(row.getLong(2)).thenReturn(900L);
                    return mapper.mapRow(row, 0);
                } catch (SQLException e) { throw new AssertionError(e); }
            }
        };
        var request = request("POST", "/api/auth/login");
        request.addHeader("X-Mathable-Origin-Secret", SECRET);
        request.addHeader("X-Mathable-Client-IP", "198.51.100.2");
        filter.doFilter(request, new MockHttpServletResponse(), (wrapped, res) ->
                new RequestContextFilter().doFilter(wrapped, res, (req, ignored) -> {
                    var limiter = new RateLimitService(jdbc);
                    limiter.checkLoginRate("a@example.com");
                    limiter.checkOtpRate("a@example.com");
                    limiter.checkOtpVerificationRate("a@example.com");
                    limiter.checkPasswordResetRate("a@example.com");
                }));
        assertThat(ipSubjects).containsExactly(TokenHashUtil.sha256("198.51.100.2"),
                TokenHashUtil.sha256("198.51.100.2"), TokenHashUtil.sha256("198.51.100.2"),
                TokenHashUtil.sha256("198.51.100.2"));
    }

    @Test
    void allowsOnlyExplicitWebhookAndHealthExceptions() throws Exception {
        for (String[] entry : new String[][] {{"POST", "/api/paddle/webhook"}, {"GET", "/actuator/health/readiness"}}) {
            var response = new MockHttpServletResponse();
            filter.doFilter(request(entry[0], entry[1]), response, (req, res) -> {});
            assertThat(response.getStatus()).isEqualTo(200);
        }
        var response = new MockHttpServletResponse();
        filter.doFilter(request("GET", "/api/paddle/webhook"), response, (req, res) -> {});
        assertThat(response.getStatus()).isEqualTo(403);
    }

    private static MockHttpServletRequest request(String method, String path) {
        var request = new MockHttpServletRequest(method, path);
        request.setRemoteAddr("172.20.0.2");
        return request;
    }
}
