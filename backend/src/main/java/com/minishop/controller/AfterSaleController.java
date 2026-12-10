package com.minishop.controller;

import com.minishop.common.result.Result;
import com.minishop.common.security.AuthUser;
import com.minishop.common.security.RequireAuth;
import com.minishop.common.security.UserContext;
import com.minishop.dto.AfterSaleApplyDTO;
import com.minishop.dto.AuditDTO;
import com.minishop.service.AfterSaleService;
import com.minishop.vo.AfterSaleVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/after-sales")
@RequiredArgsConstructor
@RequireAuth
public class AfterSaleController {

    private final AfterSaleService afterSaleService;

    @PostMapping
    public Result<Long> apply(@Valid @RequestBody AfterSaleApplyDTO dto) {
        return Result.success(afterSaleService.apply(UserContext.requireUserId(), dto));
    }

    @PatchMapping("/{id}/handle")
    @RequireAuth(roles = {"SELLER", "ADMIN"})
    public Result<Void> handle(@PathVariable Long id, @Valid @RequestBody AuditDTO dto) {
        AuthUser user = UserContext.require();
        afterSaleService.handle(user.getId(), user.getRole(), id, dto);
        return Result.success();
    }

    @GetMapping("/buyer")
    public Result<List<AfterSaleVO>> listBuyer() {
        return Result.success(afterSaleService.listBuyer(UserContext.requireUserId()));
    }

    @GetMapping("/seller")
    @RequireAuth(roles = {"SELLER"})
    public Result<List<AfterSaleVO>> listSeller() {
        return Result.success(afterSaleService.listSeller(UserContext.requireUserId()));
    }

    @GetMapping("/admin")
    @RequireAuth(roles = {"ADMIN"})
    public Result<List<AfterSaleVO>> listAdmin(@RequestParam(required = false) String status) {
        return Result.success(afterSaleService.listAdmin(status));
    }
}
