package com.minishop.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class CartVO {
    private List<ShopCartGroup> shopGroups = new ArrayList<>();
    private Integer totalCount;
    private Integer checkedCount;
    private Integer invalidCount;
    private BigDecimal checkedAmount;

    @Data
    public static class ShopCartGroup {
        private Long shopId;
        private String shopName;
        private Boolean allChecked;
        private List<CartItemVO> items = new ArrayList<>();
    }

    @Data
    public static class CartItemVO {
        private Long id;
        private Long shopId;
        private String shopName;
        private Long goodsId;
        private Long skuId;
        private String goodsName;
        private String goodsImage;
        private String specText;
        private BigDecimal price;
        private Integer stock;
        private Integer quantity;
        private Integer checked;
        private BigDecimal subtotal;
        private Boolean valid;
        private String invalidReason;
    }
}
