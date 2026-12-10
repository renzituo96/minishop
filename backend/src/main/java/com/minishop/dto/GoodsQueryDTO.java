package com.minishop.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class GoodsQueryDTO {

    private Integer pageNum = 1;
    private Integer pageSize = 12;
    private String keyword;
    private Long categoryId;
    private Long brandId;
    private Long shopId;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private Integer marketEnable;
    private String auditStatus;
    private Integer isHot;
    private Integer isNew;
    /** default / sales_desc / price_asc / price_desc / newest */
    private String sort;
}
