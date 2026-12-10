package com.minishop.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class GoodsSkuVO {

    private Long id;
    private Long goodsId;
    private String skuCode;
    private String specText;
    private String specJson;
    private String image;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private Integer stock;
}
