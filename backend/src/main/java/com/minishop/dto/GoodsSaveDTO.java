package com.minishop.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class GoodsSaveDTO {

    @NotNull(message = "商品分类不能为空")
    private Long categoryId;

    private Long brandId;

    @NotBlank(message = "商品名称不能为空")
    private String name;

    private String subtitle;
    private String mainImage;
    private List<String> galleryImages = new ArrayList<>();
    private String detailHtml;

    @NotNull(message = "销售价格不能为空")
    @DecimalMin(value = "0.01", message = "销售价格必须大于0")
    private BigDecimal price;

    private BigDecimal originalPrice;

    @Min(value = 0, message = "库存不能为负数")
    private Integer stock;

    private Integer marketEnable;
    private Integer isHot;
    private Integer isNew;

    @Valid
    private List<SkuSaveDTO> skus = new ArrayList<>();

    @Data
    public static class SkuSaveDTO {
        private Long id;
        private String skuCode;

        @NotBlank(message = "规格文案不能为空")
        private String specText;

        private String specJson;
        private String image;

        @NotNull(message = "SKU价格不能为空")
        @DecimalMin(value = "0.01", message = "SKU价格必须大于0")
        private BigDecimal price;

        private BigDecimal originalPrice;

        @NotNull(message = "SKU库存不能为空")
        @Min(value = 0, message = "SKU库存不能为负数")
        private Integer stock;
    }
}
