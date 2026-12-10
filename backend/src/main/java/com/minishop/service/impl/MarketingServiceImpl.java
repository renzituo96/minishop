package com.minishop.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.minishop.common.exception.BusinessException;
import com.minishop.common.result.ResultCode;
import com.minishop.converter.MarketingConverter;
import com.minishop.dto.CouponDTO;
import com.minishop.dto.SeckillDTO;
import com.minishop.entity.*;
import com.minishop.mapper.*;
import com.minishop.service.MarketingService;
import com.minishop.vo.MarketingVO;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MarketingServiceImpl implements MarketingService {

    private final CouponMapper couponMapper;
    private final UserCouponMapper userCouponMapper;
    private final SeckillActivityMapper seckillActivityMapper;
    private final SeckillGoodsMapper seckillGoodsMapper;
    private final HomeBannerMapper homeBannerMapper;
    private final ShopMapper shopMapper;
    private final GoodsMapper goodsMapper;
    private final GoodsSkuMapper goodsSkuMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createCoupon(Long operatorUserId, String role, CouponDTO dto) {
        Long shopId = 0L;
        if ("SELLER".equalsIgnoreCase(role)) {
            Shop shop = shopMapper.selectOne(new LambdaQueryWrapper<Shop>().eq(Shop::getOwnerUserId, operatorUserId));
            if (shop == null) throw new BusinessException(ResultCode.SHOP_NOT_FOUND);
            shopId = shop.getId();
        }
        Coupon entity = MarketingConverter.toCouponEntity(dto, shopId);
        couponMapper.insert(entity);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCoupon(Long operatorUserId, String role, Long id) {
        Coupon coupon = couponMapper.selectById(id);
        if (coupon == null) throw new BusinessException(ResultCode.COUPON_NOT_FOUND);
        if ("SELLER".equalsIgnoreCase(role)) {
            Shop shop = shopMapper.selectOne(new LambdaQueryWrapper<Shop>().eq(Shop::getOwnerUserId, operatorUserId));
            if (shop == null || !shop.getId().equals(coupon.getShopId())) {
                throw new BusinessException(ResultCode.FORBIDDEN);
            }
        }
        couponMapper.deleteById(id);
    }

    @Override
    public List<MarketingVO.CouponVO> listPublicCoupons(Long currentUserId, Long shopId) {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        LambdaQueryWrapper<Coupon> w = new LambdaQueryWrapper<Coupon>()
                .eq(Coupon::getStatus, 1)
                .le(Coupon::getStartTime, now)
                .ge(Coupon::getEndTime, now)
                .orderByDesc(Coupon::getDiscountAmount);
        if (shopId != null) {
            w.and(x -> x.eq(Coupon::getShopId, 0L).or().eq(Coupon::getShopId, shopId));
        }
        Map<Long, Shop> activeShopMap = activeShopMap();
        List<Coupon> coupons = couponMapper.selectList(w).stream()
                .filter(c -> c.getShopId() == 0L || activeShopMap.containsKey(c.getShopId()))
                .collect(Collectors.toList());
        Set<Long> receivedIds = new HashSet<>();
        if (currentUserId != null) {
            userCouponMapper.selectList(new LambdaQueryWrapper<UserCoupon>().eq(UserCoupon::getUserId, currentUserId))
                    .forEach(uc -> receivedIds.add(uc.getCouponId()));
        }
        return coupons.stream().map(c -> {
            MarketingVO.CouponVO vo = MarketingConverter.toCouponVO(c);
            Shop s = activeShopMap.get(c.getShopId());
            vo.setShopName(c.getShopId() == 0L ? "全平台通用" : (s != null ? s.getShopName() : "店铺券"));
            vo.setReceived(receivedIds.contains(c.getId()));
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public List<MarketingVO.CouponVO> listManageCoupons(Long operatorUserId, String role) {
        LambdaQueryWrapper<Coupon> w = new LambdaQueryWrapper<>();
        if ("SELLER".equalsIgnoreCase(role)) {
            Shop shop = shopMapper.selectOne(new LambdaQueryWrapper<Shop>().eq(Shop::getOwnerUserId, operatorUserId));
            if (shop == null) throw new BusinessException(ResultCode.SHOP_NOT_FOUND);
            w.eq(Coupon::getShopId, shop.getId());
        }
        w.orderByDesc(Coupon::getCreateTime);
        Map<Long, String> shopMap = shopNameMap();
        return couponMapper.selectList(w).stream().map(c -> {
            MarketingVO.CouponVO vo = MarketingConverter.toCouponVO(c);
            vo.setShopName(c.getShopId() == 0L ? "全平台通用" : shopMap.getOrDefault(c.getShopId(), "店铺券"));
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long receiveCoupon(Long userId, Long couponId) {
        // 1. 业务校验：区分不存在(6001)与不可用/未生效/已领完(6002)
        Coupon coupon = couponMapper.selectById(couponId);
        if (coupon == null) {
            throw new BusinessException(ResultCode.COUPON_NOT_FOUND);
        }
        LocalDateTime now = LocalDateTime.now();
        if (coupon.getStatus() == null || coupon.getStatus() == 0
                || (coupon.getStartTime() != null && coupon.getStartTime().isAfter(now))
                || (coupon.getEndTime() != null && coupon.getEndTime().isBefore(now))
                || coupon.getReceivedCount() >= coupon.getTotalCount()) {
            throw new BusinessException(ResultCode.COUPON_UNAVAILABLE);
        }
        if (coupon.getShopId() != null && coupon.getShopId() != 0L) {
            Shop shop = shopMapper.selectById(coupon.getShopId());
            if (shop == null || shop.getStatus() == null || shop.getStatus() != 1
                    || !"APPROVED".equalsIgnoreCase(shop.getAuditStatus())) {
                throw new BusinessException(ResultCode.COUPON_UNAVAILABLE);
            }
        }
        Long dup = userCouponMapper.selectCount(
                new LambdaQueryWrapper<UserCoupon>()
                        .eq(UserCoupon::getUserId, userId)
                        .eq(UserCoupon::getCouponId, couponId));
        if (dup != null && dup > 0) {
            throw new BusinessException(ResultCode.COUPON_ALREADY_RECEIVED);
        }

        // 2. 原子扣减可领取名额并插入用户券
        int updated = couponMapper.incrementReceivedCount(couponId);
        if (updated == 0) {
            throw new BusinessException(ResultCode.COUPON_UNAVAILABLE);
        }

        UserCoupon uc = new UserCoupon();
        uc.setUserId(userId);
        uc.setCouponId(coupon.getId());
        uc.setShopId(coupon.getShopId());
        uc.setTitle(coupon.getTitle());
        uc.setDiscountAmount(coupon.getDiscountAmount());
        uc.setMinSpend(coupon.getMinSpend());
        uc.setStatus("UNUSED");
        uc.setEndTime(coupon.getEndTime());
        uc.setCreateTime(now);
        uc.setUpdateTime(now);
        uc.setDeleted(0);
        try {
            userCouponMapper.insert(uc);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(ResultCode.COUPON_ALREADY_RECEIVED);
        }
        return uc.getId();
    }

    @Override
    public List<MarketingVO.UserCouponVO> listMyCoupons(Long userId, String status) {
        LambdaQueryWrapper<UserCoupon> w = new LambdaQueryWrapper<UserCoupon>()
                .eq(UserCoupon::getUserId, userId)
                .orderByDesc(UserCoupon::getCreateTime);
        if (StringUtils.hasText(status)) {
            w.eq(UserCoupon::getStatus, status.trim().toUpperCase());
        }
        Map<Long, String> shopMap = shopNameMap();
        return userCouponMapper.selectList(w).stream().map(uc -> {
            MarketingVO.UserCouponVO vo = MarketingConverter.toUserCouponVO(uc);
            vo.setShopName(uc.getShopId() == 0L ? "全平台通用" : shopMap.getOrDefault(uc.getShopId(), "店铺券"));
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createSeckillActivity(SeckillDTO.ActivityCreateDTO dto) {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        SeckillActivity act = new SeckillActivity();
        act.setTitle(dto.getTitle().trim());
        act.setTimeSlot(dto.getTimeSlot().trim());
        act.setStartTime(now);
        act.setEndTime(now.plusHours(24));
        act.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
        act.setCreateTime(now);
        act.setUpdateTime(now);
        act.setDeleted(0);
        seckillActivityMapper.insert(act);
        return act.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addSeckillGoods(Long operatorUserId, String role, SeckillDTO.GoodsJoinDTO dto) {
        if (seckillActivityMapper.selectById(dto.getActivityId()) == null) {
            throw new BusinessException(ResultCode.SECKILL_NOT_FOUND);
        }
        Goods goods = goodsMapper.selectById(dto.getGoodsId());
        if (goods == null) throw new BusinessException(ResultCode.GOODS_NOT_FOUND);
        GoodsSku sku = goodsSkuMapper.selectById(dto.getSkuId());
        if (sku == null || !sku.getGoodsId().equals(goods.getId())) {
            throw new BusinessException(ResultCode.SKU_NOT_FOUND);
        }
        if ("SELLER".equalsIgnoreCase(role)) {
            Shop shop = shopMapper.selectOne(new LambdaQueryWrapper<Shop>().eq(Shop::getOwnerUserId, operatorUserId));
            if (shop == null || !shop.getId().equals(goods.getShopId())) {
                throw new BusinessException(ResultCode.FORBIDDEN);
            }
        }
        LocalDateTime now = LocalDateTime.now();
        SeckillGoods sg = new SeckillGoods();
        sg.setActivityId(dto.getActivityId());
        sg.setGoodsId(goods.getId());
        sg.setSkuId(sku.getId());
        sg.setShopId(goods.getShopId());
        sg.setSeckillPrice(dto.getSeckillPrice());
        sg.setSeckillStock(dto.getSeckillStock());
        sg.setSoldCount(0);
        sg.setAuditStatus("APPROVED");
        sg.setCreateTime(now);
        sg.setUpdateTime(now);
        sg.setDeleted(0);
        seckillGoodsMapper.insert(sg);
        return sg.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteSeckillGoods(Long operatorUserId, String role, Long id) {
        SeckillGoods sg = seckillGoodsMapper.selectById(id);
        if (sg == null) throw new BusinessException(ResultCode.SECKILL_NOT_FOUND);
        if ("SELLER".equalsIgnoreCase(role)) {
            Shop shop = shopMapper.selectOne(new LambdaQueryWrapper<Shop>().eq(Shop::getOwnerUserId, operatorUserId));
            if (shop == null || !shop.getId().equals(sg.getShopId())) {
                throw new BusinessException(ResultCode.FORBIDDEN);
            }
        }
        seckillGoodsMapper.deleteById(id);
    }

    @Override
    public List<MarketingVO.SeckillActivityVO> listSeckillActivities() {
        return listSeckillActivities(true);
    }

    @Override
    public List<MarketingVO.SeckillActivityVO> listSeckillActivities(boolean onlyActive) {
        LambdaQueryWrapper<SeckillActivity> wrapper = new LambdaQueryWrapper<>();
        if (onlyActive) {
            LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
            wrapper.eq(SeckillActivity::getStatus, 1)
                    .ge(SeckillActivity::getEndTime, now)
                    .orderByAsc(SeckillActivity::getStartTime)
                    .orderByAsc(SeckillActivity::getId);
        } else {
            wrapper.orderByDesc(SeckillActivity::getStartTime)
                    .orderByDesc(SeckillActivity::getId);
        }
        List<SeckillActivity> activities = seckillActivityMapper.selectList(wrapper);
        if (activities.isEmpty()) return new ArrayList<>();

        List<SeckillGoods> allGoods = seckillGoodsMapper.selectList(
                new LambdaQueryWrapper<SeckillGoods>().eq(SeckillGoods::getAuditStatus, "APPROVED"));
        Map<Long, Goods> goodsMap = goodsMapper.selectList(null).stream()
                .collect(Collectors.toMap(Goods::getId, g -> g, (a, b) -> a));
        Map<Long, GoodsSku> skuMap = goodsSkuMapper.selectList(null).stream()
                .collect(Collectors.toMap(GoodsSku::getId, s -> s, (a, b) -> a));
        Map<Long, Shop> activeShopMap = activeShopMap();

        Map<Long, List<MarketingVO.SeckillGoodsVO>> byAct = new HashMap<>();
        for (SeckillGoods sg : allGoods) {
            Goods g = goodsMap.get(sg.getGoodsId());
            GoodsSku sku = skuMap.get(sg.getSkuId());
            Shop shop = activeShopMap.get(sg.getShopId());
            if (g == null || sku == null || shop == null) continue;
            if (g.getMarketEnable() == null || g.getMarketEnable() != 1
                    || !"APPROVED".equalsIgnoreCase(g.getAuditStatus())) {
                continue;
            }
            MarketingVO.SeckillGoodsVO gvo = new MarketingVO.SeckillGoodsVO();
            gvo.setId(sg.getId());
            gvo.setActivityId(sg.getActivityId());
            gvo.setGoodsId(g.getId());
            gvo.setSkuId(sku.getId());
            gvo.setShopId(sg.getShopId());
            gvo.setShopName(shop.getShopName());
            gvo.setGoodsName(g.getName());
            gvo.setGoodsImage(sku.getImage() != null ? sku.getImage() : g.getMainImage());
            gvo.setSpecText(sku.getSpecText());
            gvo.setOriginalPrice(sku.getPrice());
            gvo.setSeckillPrice(sg.getSeckillPrice());
            gvo.setSeckillStock(sg.getSeckillStock());
            gvo.setSoldCount(sg.getSoldCount());
            byAct.computeIfAbsent(sg.getActivityId(), k -> new ArrayList<>()).add(gvo);
        }

        return activities.stream().map(a -> {
            MarketingVO.SeckillActivityVO vo = new MarketingVO.SeckillActivityVO();
            vo.setId(a.getId());
            vo.setTitle(a.getTitle());
            vo.setTimeSlot(a.getTimeSlot());
            vo.setStartTime(a.getStartTime());
            vo.setEndTime(a.getEndTime());
            vo.setStatus(a.getStatus());
            vo.setGoodsList(byAct.getOrDefault(a.getId(), new ArrayList<>()));
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createBanner(SeckillDTO.BannerSaveDTO dto) {
        HomeBanner entity = MarketingConverter.toBannerEntity(dto);
        homeBannerMapper.insert(entity);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateBanner(Long id, SeckillDTO.BannerSaveDTO dto) {
        HomeBanner entity = homeBannerMapper.selectById(id);
        if (entity == null) throw new BusinessException(ResultCode.BANNER_NOT_FOUND);
        entity.setTitle(dto.getTitle().trim());
        entity.setSubtitle(dto.getSubtitle());
        entity.setImageUrl(dto.getImageUrl().trim());
        entity.setLinkUrl(dto.getLinkUrl());
        if (dto.getPosition() != null) entity.setPosition(dto.getPosition());
        entity.setBgColor(dto.getBgColor());
        if (dto.getSortOrder() != null) entity.setSortOrder(dto.getSortOrder());
        if (dto.getStatus() != null) entity.setStatus(dto.getStatus());
        entity.setUpdateTime(LocalDateTime.now());
        homeBannerMapper.updateById(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteBanner(Long id) {
        if (homeBannerMapper.selectById(id) == null) {
            throw new BusinessException(ResultCode.BANNER_NOT_FOUND);
        }
        homeBannerMapper.deleteById(id);
    }

    @Override
    public List<MarketingVO.HomeBannerVO> listBanners(boolean onlyEnabled) {
        LambdaQueryWrapper<HomeBanner> w = new LambdaQueryWrapper<>();
        if (onlyEnabled) w.eq(HomeBanner::getStatus, 1);
        w.orderByAsc(HomeBanner::getSortOrder).orderByAsc(HomeBanner::getId);
        return homeBannerMapper.selectList(w).stream()
                .map(MarketingConverter::toBannerVO)
                .collect(Collectors.toList());
    }

    private Map<Long, String> shopNameMap() {
        return shopMapper.selectList(null).stream()
                .collect(Collectors.toMap(Shop::getId, Shop::getShopName, (a, b) -> a));
    }

    private Map<Long, Shop> activeShopMap() {
        return shopMapper.selectList(
                        new LambdaQueryWrapper<Shop>()
                                .eq(Shop::getStatus, 1)
                                .eq(Shop::getAuditStatus, "APPROVED"))
                .stream()
                .collect(Collectors.toMap(Shop::getId, s -> s, (a, b) -> a));
    }
}
