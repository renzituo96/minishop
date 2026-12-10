package com.minishop.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class MarketingVO {

    @Data
    public static class CouponVO {
        private Long id;
        private Long shopId;
        private String shopName;
        private String title;
        private BigDecimal discountAmount;
        private BigDecimal minSpend;
        private Integer totalCount;
        private Integer receivedCount;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private Integer status;
        private Boolean received;
    }

    @Data
    public static class UserCouponVO {
        private Long id;
        private Long couponId;
        private Long shopId;
        private String shopName;
        private String title;
        private BigDecimal discountAmount;
        private BigDecimal minSpend;
        private String status;
        private LocalDateTime endTime;
        private LocalDateTime usedTime;
    }

    @Data
    public static class SeckillActivityVO {
        private Long id;
        private String title;
        private String timeSlot;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private Integer status;
        private List<SeckillGoodsVO> goodsList = new ArrayList<>();
    }

    @Data
    public static class SeckillGoodsVO {
        private Long id;
        private Long activityId;
        private Long goodsId;
        private Long skuId;
        private Long shopId;
        private String shopName;
        private String goodsName;
        private String goodsImage;
        private String specText;
        private BigDecimal originalPrice;
        private BigDecimal seckillPrice;
        private Integer seckillStock;
        private Integer soldCount;
    }

    @Data
    public static class HomeBannerVO {
        private Long id;
        private String title;
        private String subtitle;
        private String imageUrl;
        private String linkUrl;
        private String position;
        private String bgColor;
        private Integer sortOrder;
        private Integer status;
    }
}
