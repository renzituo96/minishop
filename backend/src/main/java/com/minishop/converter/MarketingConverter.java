package com.minishop.converter;

import com.minishop.dto.CouponDTO;
import com.minishop.dto.SeckillDTO;
import com.minishop.entity.Coupon;
import com.minishop.entity.HomeBanner;
import com.minishop.entity.UserCoupon;
import com.minishop.vo.MarketingVO;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public final class MarketingConverter {

    private MarketingConverter() {
    }

    public static Coupon toCouponEntity(CouponDTO dto, Long shopId) {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Coupon entity = new Coupon();
        entity.setShopId(shopId);
        entity.setTitle(dto.getTitle().trim());
        entity.setDiscountAmount(dto.getDiscountAmount());
        entity.setMinSpend(dto.getMinSpend());
        entity.setTotalCount(dto.getTotalCount());
        entity.setReceivedCount(0);
        entity.setStartTime(dto.getStartTime() != null ? dto.getStartTime().truncatedTo(ChronoUnit.SECONDS) : now);
        entity.setEndTime(dto.getEndTime() != null ? dto.getEndTime().truncatedTo(ChronoUnit.SECONDS) : now.plusDays(30));
        entity.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        entity.setDeleted(0);
        return entity;
    }

    public static MarketingVO.CouponVO toCouponVO(Coupon c) {
        MarketingVO.CouponVO vo = new MarketingVO.CouponVO();
        vo.setId(c.getId());
        vo.setShopId(c.getShopId());
        vo.setTitle(c.getTitle());
        vo.setDiscountAmount(c.getDiscountAmount());
        vo.setMinSpend(c.getMinSpend());
        vo.setTotalCount(c.getTotalCount());
        vo.setReceivedCount(c.getReceivedCount());
        vo.setStartTime(c.getStartTime());
        vo.setEndTime(c.getEndTime());
        vo.setStatus(c.getStatus());
        return vo;
    }

    public static MarketingVO.UserCouponVO toUserCouponVO(UserCoupon uc) {
        MarketingVO.UserCouponVO vo = new MarketingVO.UserCouponVO();
        vo.setId(uc.getId());
        vo.setCouponId(uc.getCouponId());
        vo.setShopId(uc.getShopId());
        vo.setTitle(uc.getTitle());
        vo.setDiscountAmount(uc.getDiscountAmount());
        vo.setMinSpend(uc.getMinSpend());
        vo.setStatus(uc.getStatus());
        vo.setEndTime(uc.getEndTime());
        vo.setUsedTime(uc.getUsedTime());
        return vo;
    }

    public static HomeBanner toBannerEntity(SeckillDTO.BannerSaveDTO dto) {
        LocalDateTime now = LocalDateTime.now();
        HomeBanner entity = new HomeBanner();
        entity.setTitle(dto.getTitle().trim());
        entity.setSubtitle(dto.getSubtitle());
        entity.setImageUrl(dto.getImageUrl().trim());
        entity.setLinkUrl(dto.getLinkUrl());
        entity.setPosition(dto.getPosition() != null ? dto.getPosition() : "HERO_BANNER");
        entity.setBgColor(dto.getBgColor());
        entity.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);
        entity.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        entity.setDeleted(0);
        return entity;
    }

    public static MarketingVO.HomeBannerVO toBannerVO(HomeBanner b) {
        MarketingVO.HomeBannerVO vo = new MarketingVO.HomeBannerVO();
        vo.setId(b.getId());
        vo.setTitle(b.getTitle());
        vo.setSubtitle(b.getSubtitle());
        vo.setImageUrl(b.getImageUrl());
        vo.setLinkUrl(b.getLinkUrl());
        vo.setPosition(b.getPosition());
        vo.setBgColor(b.getBgColor());
        vo.setSortOrder(b.getSortOrder());
        vo.setStatus(b.getStatus());
        return vo;
    }
}
