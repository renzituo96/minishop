package com.minishop.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ShopVO {

    private Long id;
    private Long ownerUserId;
    private String ownerUsername;
    private String shopName;
    private String logo;
    private String description;
    private String contactPhone;
    private String province;
    private String city;
    private String address;
    private Integer selfOperated;
    private String auditStatus;
    private String auditRemark;
    private Integer status;
    private BigDecimal descriptionScore;
    private BigDecimal serviceScore;
    private BigDecimal deliveryScore;
    private Long goodsCount;
    private LocalDateTime createTime;
}
