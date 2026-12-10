package com.minishop.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class BrandVO {

    private Long id;
    private String name;
    private String logo;
    private String description;
    private Integer sortOrder;
    private Integer status;
    private LocalDateTime createTime;
}
