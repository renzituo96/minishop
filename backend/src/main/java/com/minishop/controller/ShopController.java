package com.minishop.controller;

import com.minishop.common.result.Result;
import com.minishop.common.security.RequireAuth;
import com.minishop.common.security.UserContext;
import com.minishop.dto.AuditDTO;
import com.minishop.dto.ShopCreateDTO;
import com.minishop.service.ShopService;
import com.minishop.vo.ShopVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/shops")
@RequiredArgsConstructor
public class ShopController {

    private final ShopService shopService;

    @PostMapping("/apply")
    @RequireAuth
    public Result<Long> apply(@Valid @RequestBody ShopCreateDTO dto) {
        return Result.success(shopService.apply(UserContext.requireUserId(), dto));
    }

    @GetMapping("/{id}")
    public Result<ShopVO> getById(@PathVariable Long id) {
        return Result.success(shopService.getById(id, UserContext.get()));
    }

    @GetMapping("/my")
    @RequireAuth(roles = {"SELLER", "ADMIN"})
    public Result<ShopVO> myShop() {
        return Result.success(shopService.getByOwnerUserId(UserContext.requireUserId()));
    }

    @PutMapping("/my")
    @RequireAuth(roles = {"SELLER"})
    public Result<ShopVO> updateMyShop(@Valid @RequestBody ShopCreateDTO dto) {
        return Result.success(shopService.updateMyShop(UserContext.requireUserId(), dto));
    }

    @GetMapping
    public Result<List<ShopVO>> listPublic(@RequestParam(required = false) String keyword) {
        return Result.success(shopService.listPublic(keyword));
    }

    @GetMapping("/admin")
    @RequireAuth(roles = {"ADMIN"})
    public Result<List<ShopVO>> listAdmin(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String auditStatus) {
        return Result.success(shopService.listAdmin(keyword, auditStatus));
    }

    @PatchMapping("/{id}/audit")
    @RequireAuth(roles = {"ADMIN"})
    public Result<Void> audit(@PathVariable Long id, @Valid @RequestBody AuditDTO dto) {
        shopService.audit(id, dto);
        return Result.success();
    }

    @PatchMapping("/{id}/status")
    @RequireAuth(roles = {"ADMIN"})
    public Result<Void> updateStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        shopService.updateStatus(id, body.get("status"));
        return Result.success();
    }
}
