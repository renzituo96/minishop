package com.minishop.controller;

import com.minishop.common.result.Result;
import com.minishop.common.security.RateLimit;
import com.minishop.common.security.RequireAuth;
import com.minishop.common.security.UserContext;
import com.minishop.service.FileService;
import com.minishop.vo.FileUploadVO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RequireAuth
    @RateLimit(key = "file:upload", windowSeconds = 60, maxRequests = 40, byUser = true)
    public Result<FileUploadVO> uploadImage(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "bizType", defaultValue = "common") String bizType) {
        return Result.success(fileService.uploadImage(file, bizType, UserContext.require()));
    }
}
