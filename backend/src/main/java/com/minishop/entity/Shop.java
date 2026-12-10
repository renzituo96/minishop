package com.minishop.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("shop")
public class Shop {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long ownerUserId;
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
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    @TableLogic
    private Integer deleted;
}
