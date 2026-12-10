package com.minishop.controller;

import com.minishop.common.result.Result;
import com.minishop.common.security.AuthUser;
import com.minishop.common.security.RateLimit;
import com.minishop.common.security.RequireAuth;
import com.minishop.common.security.UserContext;
import com.minishop.dto.CouponDTO;
import com.minishop.dto.SeckillDTO;
import com.minishop.service.MarketingService;
import com.minishop.vo.MarketingVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/marketing")
@RequiredArgsConstructor
public class MarketingController {

    private final MarketingService marketingService;

    @GetMapping("/coupons")
    public Result<List<MarketingVO.CouponVO>> listPublicCoupons(@RequestParam(required = false) Long shopId) {
        AuthUser current = UserContext.get();
        return Result.success(marketingService.listPublicCoupons(current != null ? current.getId() : null, shopId));
    }

    @GetMapping("/coupons/manage")
    @RequireAuth(roles = {"SELLER", "ADMIN"})
    public Result<List<MarketingVO.CouponVO>> listManageCoupons() {
        AuthUser user = UserContext.require();
        return Result.success(marketingService.listManageCoupons(user.getId(), user.getRole()));
    }

    @PostMapping("/coupons")
    @RequireAuth(roles = {"SELLER", "ADMIN"})
    public Result<Long> createCoupon(@Valid @RequestBody CouponDTO dto) {
        AuthUser user = UserContext.require();
        return Result.success(marketingService.createCoupon(user.getId(), user.getRole(), dto));
    }

    @DeleteMapping("/coupons/{id}")
    @RequireAuth(roles = {"SELLER", "ADMIN"})
    public Result<Void> deleteCoupon(@PathVariable Long id) {
        AuthUser user = UserContext.require();
        marketingService.deleteCoupon(user.getId(), user.getRole(), id);
        return Result.success();
    }

    @PostMapping("/coupons/{id}/receive")
    @RequireAuth
    @RateLimit(key = "marketing:coupon:receive", windowSeconds = 60, maxRequests = 30, byUser = true)
    public Result<Long> receiveCoupon(@PathVariable Long id) {
        return Result.success(marketingService.receiveCoupon(UserContext.requireUserId(), id));
    }

    @GetMapping("/coupons/my")
    @RequireAuth
    public Result<List<MarketingVO.UserCouponVO>> listMyCoupons(@RequestParam(required = false) String status) {
        return Result.success(marketingService.listMyCoupons(UserContext.requireUserId(), status));
    }

    @GetMapping("/seckill")
    public Result<List<MarketingVO.SeckillActivityVO>> listSeckill() {
        return Result.success(marketingService.listSeckillActivities(true));
    }

    @GetMapping("/seckill/admin")
    @RequireAuth(roles = {"ADMIN"})
    public Result<List<MarketingVO.SeckillActivityVO>> listAdminSeckill() {
        return Result.success(marketingService.listSeckillActivities(false));
    }

    @PostMapping("/seckill/activities")
    @RequireAuth(roles = {"ADMIN"})
    public Result<Long> createSeckillActivity(@Valid @RequestBody SeckillDTO.ActivityCreateDTO dto) {
        return Result.success(marketingService.createSeckillActivity(dto));
    }

    @PostMapping("/seckill/goods")
    @RequireAuth(roles = {"SELLER", "ADMIN"})
    public Result<Long> addSeckillGoods(@Valid @RequestBody SeckillDTO.GoodsJoinDTO dto) {
        AuthUser user = UserContext.require();
        return Result.success(marketingService.addSeckillGoods(user.getId(), user.getRole(), dto));
    }

    @DeleteMapping("/seckill/goods/{id}")
    @RequireAuth(roles = {"SELLER", "ADMIN"})
    public Result<Void> deleteSeckillGoods(@PathVariable Long id) {
        AuthUser user = UserContext.require();
        marketingService.deleteSeckillGoods(user.getId(), user.getRole(), id);
        return Result.success();
    }

    @GetMapping("/banners")
    public Result<List<MarketingVO.HomeBannerVO>> listPublicBanners() {
        return Result.success(marketingService.listBanners(true));
    }

    @GetMapping("/banners/admin")
    @RequireAuth(roles = {"ADMIN"})
    public Result<List<MarketingVO.HomeBannerVO>> listAdminBanners() {
        return Result.success(marketingService.listBanners(false));
    }

    @PostMapping("/banners")
    @RequireAuth(roles = {"ADMIN"})
    public Result<Long> createBanner(@Valid @RequestBody SeckillDTO.BannerSaveDTO dto) {
        return Result.success(marketingService.createBanner(dto));
    }

    @PutMapping("/banners/{id}")
    @RequireAuth(roles = {"ADMIN"})
    public Result<Void> updateBanner(@PathVariable Long id, @Valid @RequestBody SeckillDTO.BannerSaveDTO dto) {
        marketingService.updateBanner(id, dto);
        return Result.success();
    }

    @DeleteMapping("/banners/{id}")
    @RequireAuth(roles = {"ADMIN"})
    public Result<Void> deleteBanner(@PathVariable Long id) {
        marketingService.deleteBanner(id);
        return Result.success();
    }
}
