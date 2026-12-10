package com.minishop.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CommentCreateDTO {
    @NotNull(message = "订单明细ID不能为空")
    private Long orderItemId;
    @NotNull(message = "评分不能为空")
    @Min(1)
    @Max(5)
    private Integer rating;
    @NotBlank(message = "评价内容不能为空")
    private String content;
}
