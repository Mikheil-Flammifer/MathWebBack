package com.mathweb.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mathweb.exception.TooManyRequestsException;
import com.mathweb.service.impl.RateLimitService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.filter.ForwardedHeaderFilter;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class EndpointRateLimitFilterTest {
    @Test
    void forwardedClientsHaveSeparateBucketsWithoutThreadBoundRequest() throws Exception {
        RateLimitService limiter = mock(RateLimitService.class);
        Map<String, Integer> counts = new HashMap<>();
        doAnswer(invocation -> {
            String key = invocation.getArgument(0) + ":" + invocation.getArgument(1);
            int max = invocation.getArgument(2);
            if (counts.merge(key, 1, Integer::sum) > max) {
                throw new TooManyRequestsException("Limited", 60);
            }
            return null;
        }).when(limiter).checkIpRate(anyString(), anyString(), anyInt(), anyString());

        var forwarded = new ForwardedHeaderFilter();
        var endpoint = new EndpointRateLimitFilter(limiter, new ObjectMapper());
        RequestContextHolder.resetRequestAttributes();
        for (int i = 0; i < 20; i++) {
            assertThat(call(forwarded, endpoint, "198.51.100.1")).isEqualTo(200);
        }
        assertThat(call(forwarded, endpoint, "198.51.100.1")).isEqualTo(429);
        assertThat(call(forwarded, endpoint, "198.51.100.2")).isEqualTo(200);
        verify(limiter, times(21)).checkIpRate(eq("auth"), eq("198.51.100.1"), eq(20), anyString());
        verify(limiter).checkIpRate(eq("auth"), eq("198.51.100.2"), eq(20), anyString());
    }

    private int call(ForwardedHeaderFilter forwarded, EndpointRateLimitFilter endpoint, String clientIp)
            throws Exception {
        var request = new MockHttpServletRequest("POST", "/api/auth/register");
        request.setRemoteAddr("172.20.0.2");
        request.addHeader("X-Forwarded-For", clientIp);
        request.addHeader("X-Forwarded-Proto", "https");
        var response = new MockHttpServletResponse();
        forwarded.doFilter(request, response,
                (wrapped, res) -> endpoint.doFilter(wrapped, res, new MockFilterChain()));
        return response.getStatus();
    }
}
