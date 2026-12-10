package com.minishop.controller;

import com.minishop.common.result.PageResult;
import com.minishop.common.result.Result;
import com.minishop.common.security.AuthUser;
import com.minishop.common.security.RequireAuth;
import com.minishop.common.security.UserContext;
import com.minishop.dto.AuditDTO;
import com.minishop.dto.GoodsQueryDTO;
import com.minishop.dto.GoodsSaveDTO;
import com.minishop.service.GoodsService;
import com.minishop.vo.GoodsVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/goods")
@RequiredArgsConstructor
public class GoodsController {

    private final GoodsService goodsService;

    @GetMapping
    public Result<PageResult<GoodsVO>> pagePublic(GoodsQueryDTO query) {
        return Result.success(goodsService.pagePublic(query));
    }

    @GetMapping("/{id}")
    public Result<GoodsVO> getById(@PathVariable Long id) {
        return Result.success(goodsService.getById(id, UserContext.get()));
    }

    @GetMapping("/seller")
    @RequireAuth(roles = {"SELLER"})
    public Result<PageResult<GoodsVO>> pageSeller(GoodsQueryDTO query) {
        return Result.success(goodsService.pageSeller(UserContext.requireUserId(), query));
    }

    @GetMapping("/admin")
    @RequireAuth(roles = {"ADMIN"})
    public Result<PageResult<GoodsVO>> pageAdmin(GoodsQueryDTO query) {
        return Result.success(goodsService.pageAdmin(query));
    }

    @PostMapping
    @RequireAuth(roles = {"SELLER"})
    public Result<Long> create(@Valid @RequestBody GoodsSaveDTO dto) {
        return Result.success(goodsService.create(UserContext.requireUserId(), dto));
    }

    @PutMapping("/{id}")
    @RequireAuth(roles = {"SELLER"})
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody GoodsSaveDTO dto) {
        goodsService.update(UserContext.requireUserId(), id, dto);
        return Result.success();
    }

    @PatchMapping("/{id}/market")
    @RequireAuth(roles = {"SELLER", "ADMIN"})
    public Result<Void> toggleMarket(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        AuthUser user = UserContext.require();
        goodsService.toggleMarket(user.getId(), user.getRole(), id, body.get("marketEnable"));
        return Result.success();
    }

    @PatchMapping("/{id}/audit")
    @RequireAuth(roles = {"ADMIN"})
    public Result<Void> audit(@PathVariable Long id, @Valid @RequestBody AuditDTO dto) {
        goodsService.audit(id, dto);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @RequireAuth(roles = {"SELLER", "ADMIN"})
    public Result<Void> delete(@PathVariable Long id) {
        AuthUser user = UserContext.require();
        goodsService.delete(user.getId(), user.getRole(), id);
        return Result.success();
    }

    @PostMapping("/{id}/favorite")
    @RequireAuth
    public Result<Boolean> toggleFavorite(@PathVariable Long id) {
        return Result.success(goodsService.toggleFavorite(UserContext.requireUserId(), id));
    }

    @GetMapping("/favorites")
    @RequireAuth
    public Result<List<GoodsVO>> listFavorites() {
        return Result.success(goodsService.listFavorites(UserContext.requireUserId()));
    }
}
