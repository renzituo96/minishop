package com.minishop.controller;

import com.minishop.common.result.Result;
import com.minishop.common.security.RequireAuth;
import com.minishop.common.security.UserContext;
import com.minishop.dto.CartAddDTO;
import com.minishop.service.CartService;
import com.minishop.vo.CartVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
@RequireAuth
public class CartController {

    private final CartService cartService;

    @PostMapping
    public Result<Long> add(@Valid @RequestBody CartAddDTO dto) {
        return Result.success(cartService.add(UserContext.requireUserId(), dto));
    }

    @GetMapping
    public Result<CartVO> getMyCart() {
        return Result.success(cartService.getMyCart(UserContext.requireUserId()));
    }

    @PatchMapping("/{id}/quantity")
    public Result<Void> updateQuantity(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        cartService.updateQuantity(UserContext.requireUserId(), id, body.get("quantity"));
        return Result.success();
    }

    @PatchMapping("/{id}/checked")
    public Result<Void> updateChecked(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        cartService.updateChecked(UserContext.requireUserId(), id, body.get("checked"));
        return Result.success();
    }

    @PatchMapping("/check-all")
    public Result<Void> checkAll(@RequestBody Map<String, Integer> body) {
        cartService.checkAll(UserContext.requireUserId(), body.get("checked"));
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        cartService.delete(UserContext.requireUserId(), id);
        return Result.success();
    }
}
