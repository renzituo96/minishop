package com.minishop.common.security;

import java.lang.annotation.*;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimit {

    /**
     * 限流业务标识；为空时默认使用方法签名
     */
    String key() default "";

    /**
     * 滑动时间窗口（秒）
     */
    int windowSeconds() default 60;

    /**
     * 时间窗口内允许的最大请求次数
     */
    int maxRequests() default 30;

    /**
     * 是否优先按登录用户 ID 限流（未登录时回退到客户端 IP）
     */
    boolean byUser() default false;
}
