package com.minishop.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class DashboardVO {

    @Data
    public static class AdminDashboardVO {
        private Long goodsCount;
        private Long memberCount;
        private Long orderCount;
        private Long shopCount;

        private Long waitAuditGoodsCount;
        private Long waitAuditShopCount;
        private Long waitHandleAfterSaleCount;

        private Long todayOrderCount;
        private BigDecimal todayOrderAmount;
        private BigDecimal totalGmv;
        private Long commentCount;

        private List<String> trendDates = new ArrayList<>();
        private List<Integer> trendOrderCounts = new ArrayList<>();
        private List<BigDecimal> trendTurnoverAmounts = new ArrayList<>();
        private List<Integer> trendVisits = new ArrayList<>();

        private List<HotGoodsItem> hotGoods = new ArrayList<>();
        private List<HotShopItem> hotShops = new ArrayList<>();
    }

    @Data
    public static class SellerDashboardVO {
        private ShopVO shop;
        private Long marketGoodsCount;
        private Long offShelfGoodsCount;
        private Long waitAuditGoodsCount;

        private Long allOrdersCount;
        private Long waitPayCount;
        private Long waitShipCount;
        private Long waitReceiveCount;
        private Long completedCount;
        private Long afterSaleCount;

        private Long pendingAfterSaleCount;
        private BigDecimal totalRevenue;
        private BigDecimal todayRevenue;
        private Long commentCount;

        private List<String> trendDates = new ArrayList<>();
        private List<Integer> trendOrderCounts = new ArrayList<>();
        private List<BigDecimal> trendTurnoverAmounts = new ArrayList<>();
    }

    @Data
    public static class HotGoodsItem {
        private Long id;
        private String goodsName;
        private String shopName;
        private Integer salesCount;
        private BigDecimal price;
    }

    @Data
    public static class HotShopItem {
        private Long id;
        private String shopName;
        private Long orderCount;
        private BigDecimal turnover;
    }
}
