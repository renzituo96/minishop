package com.minishop.service;

import com.minishop.dto.CouponDTO;
import com.minishop.dto.SeckillDTO;
import com.minishop.vo.MarketingVO;

import java.util.List;

public interface MarketingService {
    Long createCoupon(Long operatorUserId, String role, CouponDTO dto);
    void deleteCoupon(Long operatorUserId, String role, Long id);
    List<MarketingVO.CouponVO> listPublicCoupons(Long currentUserId, Long shopId);
    List<MarketingVO.CouponVO> listManageCoupons(Long operatorUserId, String role);
    Long receiveCoupon(Long userId, Long couponId);
    List<MarketingVO.UserCouponVO> listMyCoupons(Long userId, String status);

    Long createSeckillActivity(SeckillDTO.ActivityCreateDTO dto);
    Long addSeckillGoods(Long operatorUserId, String role, SeckillDTO.GoodsJoinDTO dto);
    void deleteSeckillGoods(Long operatorUserId, String role, Long id);
    List<MarketingVO.SeckillActivityVO> listSeckillActivities();
    List<MarketingVO.SeckillActivityVO> listSeckillActivities(boolean onlyActive);

    Long createBanner(SeckillDTO.BannerSaveDTO dto);
    void updateBanner(Long id, SeckillDTO.BannerSaveDTO dto);
    void deleteBanner(Long id);
    List<MarketingVO.HomeBannerVO> listBanners(boolean onlyEnabled);
}
