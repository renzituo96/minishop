package com.minishop.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class GoodsVO {

    private Long id;
    private Long shopId;
    private String shopName;
    private ShopVO shop;
    private Long categoryId;
    private String categoryName;
    private Long brandId;
    private String brandName;
    private String name;
    private String subtitle;
    private String mainImage;
    private List<String> galleryImages = new ArrayList<>();
    private String detailHtml;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private Integer stock;
    private Integer salesCount;
    private Integer marketEnable;
    private String auditStatus;
    private String auditRemark;
    private Integer isHot;
    private Integer isNew;
    private Boolean favorited;
    private List<GoodsSkuVO> skus = new ArrayList<>();
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
