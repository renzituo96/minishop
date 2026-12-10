package com.minishop.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("after_sale")
public class AfterSale {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String serviceSn;
    private Long orderId;
    private String orderSn;
    private Long userId;
    private Long shopId;
    private String serviceType;
    private BigDecimal refundAmount;
    private String reason;
    private String description;
    private String status;
    private String originOrderStatus;
    private String sellerRemark;
    private LocalDateTime handleTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
