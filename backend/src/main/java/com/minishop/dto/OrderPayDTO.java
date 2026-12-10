package com.minishop.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class OrderPayDTO {

    @NotEmpty(message = "请选择需要支付的订单")
    @Size(max = 50, message = "单次最多合并支付50笔订单")
    private List<@NotNull(message = "订单ID不能为空") @Positive(message = "订单ID必须为正整数") Long> orderIds;

    private String payMethod;
}
