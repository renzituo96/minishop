package com.minishop.common.security;

import com.minishop.common.exception.BusinessException;
import com.minishop.common.result.ResultCode;
import com.minishop.entity.User;
import com.minishop.mapper.UserMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;
import java.util.Objects;

@Component
@RequiredArgsConstructor
public class JwtAuthInterceptor implements HandlerInterceptor {

    private final JwtTokenProvider jwtTokenProvider;
    private final UserMapper userMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 入口无条件清空，杜绝任何场景下继承同线程上一个请求的残留身份
        UserContext.clear();
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        try {
            boolean userDisabled = false;
            String header = request.getHeader("Authorization");
            if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {
                String token = header.substring(7).trim();
                if (StringUtils.hasText(token)) {
                    try {
                        AuthUser parsed = jwtTokenProvider.parseToken(token);
                        User dbUser = userMapper.selectById(parsed.getId());
                        if (dbUser == null) {
                            UserContext.clear();
                        } else if (dbUser.getStatus() == null || dbUser.getStatus() == 0) {
                            userDisabled = true;
                            UserContext.clear();
                        } else {
                            int dbVersion = dbUser.getTokenVersion() != null ? dbUser.getTokenVersion() : 0;
                            int tokenVersion = parsed.getTokenVersion() != null ? parsed.getTokenVersion() : 0;
                            if (!Objects.equals(dbVersion, tokenVersion)) {
                                UserContext.clear();
                            } else {
                                UserContext.set(new AuthUser(
                                        dbUser.getId(),
                                        dbUser.getUsername(),
                                        dbUser.getRole(),
                                        dbVersion
                                ));
                            }
                        }
                    } catch (Exception ignored) {
                        UserContext.clear();
                    }
                }
            }

            if (handler instanceof HandlerMethod handlerMethod) {
                RequireAuth requireAuth = handlerMethod.getMethodAnnotation(RequireAuth.class);
                if (requireAuth == null) {
                    requireAuth = handlerMethod.getBeanType().getAnnotation(RequireAuth.class);
                }
                if (requireAuth != null) {
                    AuthUser user = UserContext.get();
                    if (user == null) {
                        if (userDisabled) {
                            throw new BusinessException(ResultCode.UNAUTHORIZED, "账号已被禁用，请重新登录");
                        }
                        throw new BusinessException(ResultCode.UNAUTHORIZED);
                    }
                    String[] allowedRoles = requireAuth.roles();
                    if (allowedRoles.length > 0 && Arrays.stream(allowedRoles).noneMatch(r -> r.equalsIgnoreCase(user.getRole()))) {
                        throw new BusinessException(ResultCode.FORBIDDEN);
                    }
                }
            }
            return true;
        } catch (RuntimeException ex) {
            // preHandle 抛出异常时 Spring 不会回调本拦截器的 afterCompletion，此处立即清空上下文
            UserContext.clear();
            throw ex;
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }
}
