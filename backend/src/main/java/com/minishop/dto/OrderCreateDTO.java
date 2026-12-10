package com.minishop.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class OrderCreateDTO {

    @NotNull(message = "请选择收货地址")
    private Long addressId;

    private Long userCouponId;
    private String buyerRemark;

    /** 直接购买模式参数（不传则默认从购物车已勾选商品结算） */
    private Long directSkuId;
    private Integer directQuantity;
    private Long seckillGoodsId;
}
