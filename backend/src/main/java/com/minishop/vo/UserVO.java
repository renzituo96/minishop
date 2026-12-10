package com.minishop.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class UserVO {

    private Long id;
    private String username;
    private String nickname;
    private String role;
    private String phone;
    private String email;
    private String avatar;
    private Integer status;
    private BigDecimal balance;
    private Integer points;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
