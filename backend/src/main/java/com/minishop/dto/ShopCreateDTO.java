package com.minishop.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ShopCreateDTO {

    @NotBlank(message = "店铺名称不能为空")
    private String shopName;
    private String logo;
    private String description;
    private String contactPhone;
    private String province;
    private String city;
    private String address;
}
