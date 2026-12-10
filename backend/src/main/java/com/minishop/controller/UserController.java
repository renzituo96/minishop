package com.minishop.controller;

import com.minishop.common.exception.BusinessException;
import com.minishop.common.result.PageResult;
import com.minishop.common.result.Result;
import com.minishop.common.result.ResultCode;
import com.minishop.common.security.AuthUser;
import com.minishop.common.security.RequireAuth;
import com.minishop.common.security.UserContext;
import com.minishop.dto.UserCreateDTO;
import com.minishop.dto.UserUpdateDTO;
import com.minishop.service.UserService;
import com.minishop.vo.UserVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping
    @RequireAuth(roles = {"ADMIN"})
    public Result<Long> create(@Valid @RequestBody UserCreateDTO dto) {
        return Result.success(userService.create(dto));
    }

    @GetMapping("/{id}")
    @RequireAuth
    public Result<UserVO> getById(@PathVariable Long id) {
        AuthUser current = UserContext.require();
        if (!"ADMIN".equalsIgnoreCase(current.getRole()) && !current.getId().equals(id)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        return Result.success(userService.getById(id));
    }

    @GetMapping
    @RequireAuth(roles = {"ADMIN"})
    public Result<List<UserVO>> list() {
        return Result.success(userService.list());
    }

    @GetMapping("/page")
    @RequireAuth(roles = {"ADMIN"})
    public Result<PageResult<UserVO>> page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String role) {
        return Result.success(userService.page(pageNum, pageSize, keyword, role));
    }

    @PutMapping("/profile")
    @RequireAuth
    public Result<UserVO> updateProfile(@Valid @RequestBody UserUpdateDTO dto) {
        return Result.success(userService.updateProfile(UserContext.requireUserId(), dto));
    }

    @PostMapping("/recharge")
    @RequireAuth
    public Result<Void> recharge(@RequestBody Map<String, BigDecimal> body) {
        userService.recharge(UserContext.requireUserId(), body.get("amount"));
        return Result.success();
    }

    @PatchMapping("/{id}/status")
    @RequireAuth(roles = {"ADMIN"})
    public Result<Void> updateStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        userService.updateStatus(id, body.get("status"));
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @RequireAuth(roles = {"ADMIN"})
    public Result<Void> delete(@PathVariable Long id) {
        userService.deleteById(id);
        return Result.success();
    }
}
