package com.minishop.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CouponDTO {
    @NotBlank(message = "优惠券名称不能为空")
    private String title;
    @NotNull(message = "面额不能为空")
    @DecimalMin("0.01")
    private BigDecimal discountAmount;
    @NotNull(message = "使用门槛不能为空")
    @DecimalMin("0.00")
    private BigDecimal minSpend;
    @NotNull(message = "发行量不能为空")
    @Min(1)
    private Integer totalCount;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer status;
}
