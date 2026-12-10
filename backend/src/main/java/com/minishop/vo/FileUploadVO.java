package com.minishop.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FileUploadVO {

    private String url;
    private String filename;
    private String originalName;
    private String contentType;
    private Long size;
}
