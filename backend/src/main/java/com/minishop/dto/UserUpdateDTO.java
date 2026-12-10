package com.minishop.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UserUpdateDTO {

    @NotBlank(message = "昵称不能为空")
    private String nickname;
    private String phone;
    private String email;
    private String avatar;
    private String password;
}
