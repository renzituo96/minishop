package com.minishop.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class OrderVO {
    private Long id;
    private String orderSn;
    private Long userId;
    private String buyerUsername;
    private Long shopId;
    private String shopName;
    private BigDecimal totalAmount;
    private BigDecimal discountAmount;
    private BigDecimal freightAmount;
    private BigDecimal payAmount;
    private String payMethod;
    private String orderStatus;
    private String receiverName;
    private String receiverPhone;
    private String receiverAddress;
    private String buyerRemark;
    private String logisticsCompany;
    private String trackingNo;
    private LocalDateTime payTime;
    private LocalDateTime shipTime;
    private LocalDateTime receiveTime;
    private LocalDateTime cancelTime;
    private LocalDateTime createTime;
    private List<OrderItemVO> items = new ArrayList<>();

    @Data
    public static class OrderItemVO {
        private Long id;
        private Long orderId;
        private Long goodsId;
        private Long skuId;
        private String goodsName;
        private String goodsImage;
        private String specText;
        private BigDecimal unitPrice;
        private Integer quantity;
        private BigDecimal subtotalAmount;
        private Integer commented;
    }
}
