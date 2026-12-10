package com.minishop.common.security;

import com.minishop.common.exception.BusinessException;
import com.minishop.common.result.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final int MAX_BUCKETS = 10_000;
    private static final Set<String> LOOPBACK_ADDRS = Set.of("127.0.0.1", "::1", "0:0:0:0:0:0:0:1");

    private final ConcurrentHashMap<String, Deque<Long>> buckets = new ConcurrentHashMap<>();

    @Value("${minishop.rate-limit.enabled:true}")
    private boolean enabled;

    @Value("${minishop.rate-limit.trust-proxy:false}")
    private boolean trustProxy;

    @Value("${minishop.rate-limit.trusted-proxies:}")
    private String trustedProxiesConfig;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!enabled || "OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        RateLimit rateLimit = handlerMethod.getMethodAnnotation(RateLimit.class);
        if (rateLimit == null) {
            return true;
        }

        String bizKey = StringUtils.hasText(rateLimit.key())
                ? rateLimit.key()
                : handlerMethod.getBeanType().getSimpleName() + "#" + handlerMethod.getMethod().getName();
        String subject = resolveSubject(request, rateLimit.byUser());
        String bucketKey = bizKey + ":" + subject;

        long now = System.currentTimeMillis();
        long windowMillis = Math.max(1, rateLimit.windowSeconds()) * 1000L;
        int limit = Math.max(1, rateLimit.maxRequests());

        if (buckets.size() > MAX_BUCKETS) {
            pruneExpired(now, windowMillis);
        }

        Deque<Long> timestamps = buckets.computeIfAbsent(bucketKey, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            long cutoff = now - windowMillis;
            while (!timestamps.isEmpty() && timestamps.peekFirst() <= cutoff) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= limit) {
                throw new BusinessException(ResultCode.TOO_MANY_REQUESTS);
            }
            timestamps.addLast(now);
        }
        return true;
    }

    public void reset() {
        buckets.clear();
    }

    private String resolveSubject(HttpServletRequest request, boolean byUser) {
        if (byUser) {
            AuthUser user = UserContext.get();
            if (user != null && user.getId() != null) {
                return "u:" + user.getId();
            }
        }
        String remoteAddr = StringUtils.hasText(request.getRemoteAddr())
                ? request.getRemoteAddr().trim()
                : "unknown";
        if (trustProxy && isTrustedProxy(remoteAddr)) {
            String forwarded = request.getHeader("X-Forwarded-For");
            if (StringUtils.hasText(forwarded)) {
                int comma = forwarded.indexOf(',');
                String clientIp = (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
                if (StringUtils.hasText(clientIp)) {
                    return "ip:" + clientIp;
                }
            }
        }
        return "ip:" + remoteAddr;
    }

    private boolean isTrustedProxy(String remoteAddr) {
        if (!StringUtils.hasText(trustedProxiesConfig)) {
            return LOOPBACK_ADDRS.contains(remoteAddr);
        }
        Set<String> allowed = Arrays.stream(trustedProxiesConfig.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .collect(Collectors.toSet());
        return allowed.contains(remoteAddr);
    }

    private void pruneExpired(long now, long windowMillis) {
        long cutoff = now - windowMillis;
        buckets.entrySet().removeIf(entry -> {
            Deque<Long> q = entry.getValue();
            synchronized (q) {
                while (!q.isEmpty() && q.peekFirst() <= cutoff) {
                    q.pollFirst();
                }
                return q.isEmpty();
            }
        });
    }
}
