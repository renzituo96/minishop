package com.minishop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AfterSaleApplyDTO {
    @NotNull(message = "订单ID不能为空")
    private Long orderId;
    @NotBlank(message = "请选择售后类型")
    private String serviceType; // REFUND_ONLY / RETURN_REFUND
    @NotBlank(message = "请填写申请原因")
    private String reason;
    private String description;
}
