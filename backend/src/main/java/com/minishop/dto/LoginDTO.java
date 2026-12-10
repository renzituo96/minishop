package com.minishop.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginDTO {

    @NotBlank(message = "请输入用户名")
    private String username;

    @NotBlank(message = "请输入密码")
    private String password;

    /** 可选：限制登录端角色 BUYER / SELLER / ADMIN */
    private String expectedRole;
}
