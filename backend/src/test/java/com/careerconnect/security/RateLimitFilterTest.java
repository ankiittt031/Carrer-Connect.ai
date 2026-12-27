package com.careerconnect.security;

import com.careerconnect.config.AppProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class RateLimitFilterTest {

    private RateLimitFilter filter;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getRateLimit().setEnabled(true);
        props.getRateLimit().setAuthRequestsPerMinute(2);
        props.getSecurity().setTrustForwardedHeaders(false);
        props.getRedis().setEnabled(false);

        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        StaticListableBeanFactory factory = new StaticListableBeanFactory();
        filter = new RateLimitFilter(props, mapper, factory.getBeanProvider(StringRedisTemplate.class));
    }

    @Test
    void enforcesLimitAndIgnoresSpoofedForwardedForHeader() throws Exception {
        FilterChain chain = mock(FilterChain.class);

        for (int i = 0; i < 3; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/v1/auth/login");
            req.setRemoteAddr("10.0.0.5");
            // Attempt to spoof a fresh IP on every request
            req.addHeader("X-Forwarded-For", "192.0.2." + (i + 1));
            MockHttpServletResponse res = new MockHttpServletResponse();

            filter.doFilter(req, res, chain);

            if (i < 2) {
                assertThat(res.getStatus()).isEqualTo(200);
            } else {
                assertThat(res.getStatus()).isEqualTo(429);
                assertThat(res.getHeader("Retry-After")).isEqualTo("60");
            }
        }
        verify(chain, times(2)).doFilter(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }
}
