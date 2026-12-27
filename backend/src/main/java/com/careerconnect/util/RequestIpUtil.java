package com.careerconnect.util;

import jakarta.servlet.http.HttpServletRequest;

public final class RequestIpUtil {

    private RequestIpUtil() {}

    /**
     * Resolves client IP safely. Only honors X-Forwarded-For when explicitly running behind
     * a trusted reverse proxy (e.g. Nginx / cloud load balancer).
     */
    public static String resolveClientIp(HttpServletRequest request, boolean trustForwardedHeaders) {
        if (request == null) {
            return "unknown";
        }
        if (trustForwardedHeaders) {
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                String first = forwarded.split(",")[0].trim();
                if (!first.isEmpty() && first.length() <= 64) {
                    return first;
                }
            }
            String realIp = request.getHeader("X-Real-IP");
            if (realIp != null && !realIp.isBlank() && realIp.trim().length() <= 64) {
                return realIp.trim();
            }
        }
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
    }
}
