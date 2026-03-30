package com.omni.omniagent.infrastructure.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.omni.omniagent.infrastructure.web.dto.ErrorResponse;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Token-bucket rate limiter backed by Bucket4j.
 *
 * <p>Each user gets their own bucket with capacity {@code b=5} and
 * refill rate {@code r=1 token per 10 seconds}. The bucket is keyed
 * by the authenticated principal name, falling back to the
 * {@code X-User-ID} header, then the remote IP address.</p>
 *
 * <p>Math: T(t) = min(b, T(t_last) + r * (t - t_last))</p>
 */
@Component
@Slf4j
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final int BUCKET_CAPACITY = 5;
    private static final int REFILL_TOKENS = 1;
    private static final Duration REFILL_PERIOD = Duration.ofSeconds(10);

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Create a fresh bucket for a user.
     */
    private Bucket createNewBucket() {
        return Bucket.builder()
                .addLimit(Bandwidth.builder()
                        .capacity(BUCKET_CAPACITY)
                        .refillIntervally(REFILL_TOKENS, REFILL_PERIOD)
                        .build())
                .build();
    }

    /**
     * Resolve a stable user identifier from the request context.
     * Priority: SecurityContext principal → X-User-ID header → remote IP.
     */
    public String resolveUserId(HttpServletRequest request) {
        // 1. Try authenticated principal
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            return auth.getName();
        }
        // 2. Fallback: custom header
        String headerUserId = request.getHeader("X-User-ID");
        if (headerUserId != null && !headerUserId.isBlank()) {
            return headerUserId;
        }
        // 3. Last resort: IP address
        return request.getRemoteAddr();
    }

    /**
     * Check if the given user has tokens remaining.
     * Exposed publicly so the WebSocket controller can reuse the same bucket map.
     */
    public boolean tryConsume(String userId) {
        Bucket bucket = buckets.computeIfAbsent(userId, k -> createNewBucket());
        return bucket.tryConsume(1);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {

        String userId = resolveUserId(request);
        log.debug("Rate-limit check for user: {}", userId);

        if (tryConsume(userId)) {
            return true;
        }

        log.warn("RATE_LIMIT_EXCEEDED: User {} exceeded the rate limit of {}/{}", userId, BUCKET_CAPACITY, REFILL_PERIOD);
        response.setStatus(429);
        response.setContentType("application/json");
        response.getWriter().write(objectMapper.writeValueAsString(
                ErrorResponse.builder()
                        .code("RATE_LIMITED")
                        .message("Slow down! You're sending requests too fast. Please wait a few seconds.")
                        .build()));
        return false;
    }
}
