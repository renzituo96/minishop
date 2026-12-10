package com.minishop.controller;

import com.minishop.common.result.Result;
import com.minishop.common.security.RateLimit;
import com.minishop.common.security.RequireAuth;
import com.minishop.common.security.UserContext;
import com.minishop.dto.LoginDTO;
import com.minishop.dto.UserCreateDTO;
import com.minishop.service.UserService;
import com.minishop.vo.LoginVO;
import com.minishop.vo.UserVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @PostMapping("/login")
    @RateLimit(key = "auth:login", windowSeconds = 60, maxRequests = 60)
    public Result<LoginVO> login(@Valid @RequestBody LoginDTO dto) {
        return Result.success(userService.login(dto));
    }

    @PostMapping("/register")
    @RateLimit(key = "auth:register", windowSeconds = 60, maxRequests = 20)
    public Result<LoginVO> register(@Valid @RequestBody UserCreateDTO dto) {
        return Result.success(userService.register(dto));
    }

    @GetMapping("/me")
    @RequireAuth
    public Result<UserVO> me() {
        return Result.success(userService.getById(UserContext.requireUserId()));
    }
}
