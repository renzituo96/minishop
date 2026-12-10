package com.minishop.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class AfterSaleVO {
    private Long id;
    private String serviceSn;
    private Long orderId;
    private String orderSn;
    private Long userId;
    private String buyerUsername;
    private Long shopId;
    private String shopName;
    private String serviceType;
    private BigDecimal refundAmount;
    private String reason;
    private String description;
    private String status;
    private String sellerRemark;
    private LocalDateTime handleTime;
    private LocalDateTime createTime;
}
