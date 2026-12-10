package com.minishop.service;

import com.minishop.common.security.AuthUser;
import com.minishop.vo.FileUploadVO;
import org.springframework.web.multipart.MultipartFile;

public interface FileService {

    FileUploadVO uploadImage(MultipartFile file, String bizType, AuthUser currentUser);
}
