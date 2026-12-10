package com.minishop.common.security;

import com.minishop.common.exception.BusinessException;
import com.minishop.common.result.ResultCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 账号维度登录失败防爆破保护：同账号在窗口期内连续密码错误达到阈值后临时锁定。
 */
@Component
public class LoginAttemptGuard {

    private static final int MAX_RECORDS = 10_000;

    private final ConcurrentHashMap<String, AttemptState> states = new ConcurrentHashMap<>();

    @Value("${minishop.rate-limit.enabled:true}")
    private boolean enabled;

    @Value("${minishop.rate-limit.login-fail-max:10}")
    private int maxFailures;

    @Value("${minishop.rate-limit.login-fail-window-seconds:300}")
    private int windowSeconds;

    @Value("${minishop.rate-limit.login-lock-seconds:300}")
    private int lockSeconds;

    private static final class AttemptState {
        final Deque<Long> failureTimestamps = new ArrayDeque<>();
        long lockedUntilMillis = 0L;
    }

    public void checkNotLocked(String username) {
        if (!enabled || maxFailures <= 0 || !StringUtils.hasText(username)) {
            return;
        }
        String key = normalize(username);
        AttemptState state = states.get(key);
        if (state == null) {
            return;
        }
        long now = System.currentTimeMillis();
        synchronized (state) {
            if (state.lockedUntilMillis > now) {
                throw new BusinessException(ResultCode.TOO_MANY_REQUESTS, "该账号登录失败次数过多，请稍后再试");
            }
            if (state.lockedUntilMillis > 0 && state.lockedUntilMillis <= now) {
                state.lockedUntilMillis = 0L;
            }
        }
    }

    public void recordFailure(String username) {
        if (!enabled || maxFailures <= 0 || !StringUtils.hasText(username)) {
            return;
        }
        long now = System.currentTimeMillis();
        if (states.size() > MAX_RECORDS) {
            prune(now);
        }
        String key = normalize(username);
        AttemptState state = states.computeIfAbsent(key, k -> new AttemptState());
        long cutoff = now - Math.max(1, windowSeconds) * 1000L;
        synchronized (state) {
            while (!state.failureTimestamps.isEmpty() && state.failureTimestamps.peekFirst() <= cutoff) {
                state.failureTimestamps.pollFirst();
            }
            state.failureTimestamps.addLast(now);
            if (state.failureTimestamps.size() >= maxFailures) {
                state.lockedUntilMillis = now + Math.max(1, lockSeconds) * 1000L;
                state.failureTimestamps.clear();
            }
        }
    }

    public void clear(String username) {
        if (!StringUtils.hasText(username)) {
            return;
        }
        states.remove(normalize(username));
    }

    public void reset() {
        states.clear();
    }

    private String normalize(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }

    private void prune(long now) {
        long cutoff = now - Math.max(1, windowSeconds) * 1000L;
        states.entrySet().removeIf(entry -> {
            AttemptState st = entry.getValue();
            synchronized (st) {
                if (st.lockedUntilMillis > now) {
                    return false;
                }
                while (!st.failureTimestamps.isEmpty() && st.failureTimestamps.peekFirst() <= cutoff) {
                    st.failureTimestamps.pollFirst();
                }
                return st.failureTimestamps.isEmpty();
            }
        });
    }
}
