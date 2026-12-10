package com.minishop.controller;

import com.minishop.common.result.PageResult;
import com.minishop.common.result.Result;
import com.minishop.common.security.AuthUser;
import com.minishop.common.security.RequireAuth;
import com.minishop.common.security.UserContext;
import com.minishop.dto.OrderCreateDTO;
import com.minishop.dto.OrderPayDTO;
import com.minishop.dto.OrderShipDTO;
import com.minishop.service.OrderService;
import com.minishop.vo.OrderVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@RequireAuth
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public Result<List<OrderVO>> create(@Valid @RequestBody OrderCreateDTO dto) {
        return Result.success(orderService.create(UserContext.requireUserId(), dto));
    }

    @PostMapping("/pay")
    public Result<Void> pay(@Valid @RequestBody OrderPayDTO dto) {
        orderService.pay(UserContext.requireUserId(), dto.getOrderIds(), dto.getPayMethod());
        return Result.success();
    }

    @PatchMapping("/{id}/ship")
    @RequireAuth(roles = {"SELLER"})
    public Result<Void> ship(@PathVariable Long id, @Valid @RequestBody OrderShipDTO dto) {
        orderService.ship(UserContext.requireUserId(), id, dto);
        return Result.success();
    }

    @PatchMapping("/{id}/receive")
    public Result<Void> confirmReceive(@PathVariable Long id) {
        orderService.confirmReceive(UserContext.requireUserId(), id);
        return Result.success();
    }

    @PatchMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        AuthUser user = UserContext.require();
        orderService.cancel(user.getId(), user.getRole(), id);
        return Result.success();
    }

    @GetMapping("/{id}")
    public Result<OrderVO> getById(@PathVariable Long id) {
        AuthUser user = UserContext.require();
        return Result.success(orderService.getById(user.getId(), user.getRole(), id));
    }

    @GetMapping("/buyer")
    public Result<PageResult<OrderVO>> pageBuyer(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        return Result.success(orderService.pageBuyer(UserContext.requireUserId(), pageNum, pageSize, status, keyword));
    }

    @GetMapping("/seller")
    @RequireAuth(roles = {"SELLER"})
    public Result<PageResult<OrderVO>> pageSeller(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        return Result.success(orderService.pageSeller(UserContext.requireUserId(), pageNum, pageSize, status, keyword));
    }

    @GetMapping("/admin")
    @RequireAuth(roles = {"ADMIN"})
    public Result<PageResult<OrderVO>> pageAdmin(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        return Result.success(orderService.pageAdmin(pageNum, pageSize, status, keyword));
    }
}
