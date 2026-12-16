package com.kinleaf.familytree.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final int MAX_ENTRIES = 10_000;
    private static final long WINDOW_MILLIS = 60_000L;

    private static final class Bucket {
        volatile long windowStartMillis;
        final AtomicInteger count = new AtomicInteger(0);

        Bucket(long windowStartMillis) {
            this.windowStartMillis = windowStartMillis;
        }
    }

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        String method = request.getMethod();
        int limit = resolveLimit(path, method);
        if (limit <= 0) {
            filterChain.doFilter(request, response);
            return;
        }

        if (buckets.size() > MAX_ENTRIES) {
            cleanupExpired();
        }

        String key = resolveBucketGroup(path) + "|" + resolveClientIp(request);
        long now = System.currentTimeMillis();
        Bucket bucket = buckets.computeIfAbsent(key, k -> new Bucket(now));

        int currentCount;
        synchronized (bucket) {
            if (now - bucket.windowStartMillis >= WINDOW_MILLIS) {
                bucket.windowStartMillis = now;
                bucket.count.set(0);
            }
            currentCount = bucket.count.incrementAndGet();
        }

        if (currentCount > limit) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setHeader("Retry-After", "60");
            response.getWriter().write("{\"timestamp\":\"" + Instant.now() + "\",\"status\":429,\"error\":\"Too Many Requests\",\"message\":\"Too many requests. Please wait a minute and try again.\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    public void resetBuckets() {
        buckets.clear();
    }

    private int resolveLimit(String path, String method) {
        if (!"POST".equalsIgnoreCase(method)) {
            return 0;
        }
        if ("/api/auth/login".equals(path)) return 15;
        if ("/api/auth/register".equals(path)) return 10;
        if ("/api/auth/forgot-password".equals(path) || "/api/auth/reset-password".equals(path)) return 8;
        if (path.startsWith("/api/invites") || path.matches("^/api/trees/\\d+/invites.*$")) return 25;
        return 0;
    }

    private String resolveBucketGroup(String path) {
        if (path.startsWith("/api/auth/")) return path;
        if (path.contains("/invites")) return "/api/invites";
        return path;
    }

    private String resolveClientIp(HttpServletRequest request) {
        String remote = request.getRemoteAddr();
        return remote != null ? remote : "unknown";
    }

    private void cleanupExpired() {
        long cutoff = System.currentTimeMillis() - WINDOW_MILLIS;
        buckets.entrySet().removeIf(entry -> entry.getValue().windowStartMillis < cutoff);
    }
}
