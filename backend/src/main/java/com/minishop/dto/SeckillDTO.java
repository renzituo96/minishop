package com.minishop.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class SeckillDTO {
    @Data
    public static class ActivityCreateDTO {
        @NotBlank(message = "活动标题不能为空")
        private String title;
        @NotBlank(message = "场次时间段不能为空")
        private String timeSlot;
        private Integer status;
    }

    @Data
    public static class GoodsJoinDTO {
        @NotNull(message = "请选择秒杀场次")
        private Long activityId;
        @NotNull(message = "请选择商品")
        private Long goodsId;
        @NotNull(message = "请选择规格")
        private Long skuId;
        @NotNull(message = "请填写秒杀价")
        @DecimalMin("0.01")
        private BigDecimal seckillPrice;
        @NotNull(message = "请填写秒杀库存")
        @Min(1)
        private Integer seckillStock;
    }

    @Data
    public static class BannerSaveDTO {
        @NotBlank(message = "标题不能为空")
        private String title;
        private String subtitle;
        @NotBlank(message = "图片地址不能为空")
        private String imageUrl;
        private String linkUrl;
        private String position;
        private String bgColor;
        private Integer sortOrder;
        private Integer status;
    }
}
