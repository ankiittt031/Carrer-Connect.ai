package com.careerconnect.security;

import com.careerconnect.config.AppProperties;
import com.careerconnect.dto.response.ErrorResponse;
import com.careerconnect.util.RequestIpUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);
    private static final String REDIS_PREFIX = "ratelimit:";

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final ObjectProvider<StringRedisTemplate> redisTemplateProvider;
    private final Map<String, WindowCounter> localBuckets = new ConcurrentHashMap<>();

    public RateLimitFilter(
            AppProperties appProperties,
            ObjectMapper objectMapper,
            ObjectProvider<StringRedisTemplate> redisTemplateProvider
    ) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
        this.redisTemplateProvider = redisTemplateProvider;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (!appProperties.getRateLimit().isEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        if (!path.startsWith("/api/")) {
            filterChain.doFilter(request, response);
            return;
        }

        boolean isAuthEndpoint = path.startsWith("/api/v1/auth/login")
                || path.startsWith("/api/v1/auth/register")
                || path.startsWith("/api/v1/auth/forgot-password")
                || path.startsWith("/api/v1/auth/reset-password");

        int limit = isAuthEndpoint
                ? appProperties.getRateLimit().getAuthRequestsPerMinute()
                : appProperties.getRateLimit().getApiRequestsPerMinute();

        String ip = RequestIpUtil.resolveClientIp(request, appProperties.getSecurity().isTrustForwardedHeaders());
        long nowMinute = Instant.now().getEpochSecond() / 60L;
        String bucketKey = ip + ":" + (isAuthEndpoint ? "auth" : "api") + ":" + nowMinute;

        long current = incrementCounter(bucketKey, nowMinute);

        response.setHeader("X-RateLimit-Limit", String.valueOf(limit));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(Math.max(0L, limit - current)));

        if (current > limit) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", "60");
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            ErrorResponse body = new ErrorResponse(
                    Instant.now(),
                    HttpStatus.TOO_MANY_REQUESTS.value(),
                    "Too Many Requests",
                    "Rate limit exceeded. Please wait a minute and try again.",
                    path,
                    MDC.get("requestId"),
                    null
            );
            objectMapper.writeValue(response.getWriter(), body);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private long incrementCounter(String bucketKey, long nowMinute) {
        if (appProperties.getRedis().isEnabled()) {
            StringRedisTemplate redis = redisTemplateProvider.getIfAvailable();
            if (redis != null) {
                try {
                    Long count = redis.opsForValue().increment(REDIS_PREFIX + bucketKey);
                    if (count != null && count == 1L) {
                        redis.expire(REDIS_PREFIX + bucketKey, Duration.ofSeconds(70));
                    }
                    return count != null ? count : 1L;
                } catch (Exception ex) {
                    log.warn("Redis rate limiter unavailable, falling back to local counter: {}", ex.getMessage());
                }
            }
        }

        WindowCounter counter = localBuckets.compute(bucketKey, (k, existing) -> {
            if (existing == null) {
                return new WindowCounter(nowMinute, new AtomicInteger(1));
            }
            existing.count.incrementAndGet();
            return existing;
        });

        if (localBuckets.size() > 5000) {
            localBuckets.entrySet().removeIf(e -> e.getValue().minuteBucket < nowMinute - 1);
        }
        return counter.count.get();
    }

    private record WindowCounter(long minuteBucket, AtomicInteger count) {}
}
