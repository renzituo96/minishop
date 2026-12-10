package com.minishop.service.impl;

import com.minishop.common.exception.BusinessException;
import com.minishop.common.result.ResultCode;
import com.minishop.common.security.AuthUser;
import com.minishop.service.FileService;
import com.minishop.vo.FileUploadVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
public class FileServiceImpl implements FileService {

    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyyMM");

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif");

    private static final Map<String, Set<String>> BIZ_ALLOWED_ROLES = Map.of(
            "goods", Set.of("SELLER", "ADMIN"),
            "shop", Set.of("BUYER", "SELLER", "ADMIN"),
            "brand", Set.of("ADMIN"),
            "banner", Set.of("ADMIN"),
            "avatar", Set.of("BUYER", "SELLER", "ADMIN"),
            "common", Set.of("BUYER", "SELLER", "ADMIN")
    );

    @Value("${minishop.upload.dir:./uploads}")
    private String uploadDir;

    @Value("${minishop.upload.max-size-bytes:5242880}")
    private long maxSizeBytes;

    @Override
    public FileUploadVO uploadImage(MultipartFile file, String bizType, AuthUser currentUser) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请选择要上传的图片文件");
        }
        if (file.getSize() > maxSizeBytes) {
            long maxMb = Math.max(1L, maxSizeBytes / (1024 * 1024));
            throw new BusinessException(ResultCode.BAD_REQUEST, "图片大小不能超过 " + maxMb + "MB");
        }

        String normalizedBiz = normalizeAndAuthorizeBizType(bizType, currentUser);
        String originalName = sanitizeOriginalName(file.getOriginalFilename());
        validateOriginalExtension(originalName);

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            log.error("读取上传文件失败", ex);
            throw new BusinessException(ResultCode.SYSTEM_ERROR, "读取上传文件失败，请重试");
        }
        if (bytes.length == 0 || bytes.length > maxSizeBytes) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "上传图片为空或超出大小限制");
        }

        DetectedImage detected = detectAndValidateImage(bytes);

        String monthDir = LocalDate.now().format(MONTH_FORMATTER);
        String storedFilename = UUID.randomUUID().toString().replace("-", "") + "." + detected.extension();

        Path rootPath = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path targetDir = rootPath.resolve(normalizedBiz).resolve(monthDir).normalize();
        Path targetFile = targetDir.resolve(storedFilename).normalize();
        if (!targetFile.startsWith(rootPath)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "非法的存储路径");
        }

        try {
            Files.createDirectories(targetDir);
            Files.write(targetFile, bytes);
        } catch (IOException ex) {
            log.error("保存上传图片失败: target={}", targetFile, ex);
            throw new BusinessException(ResultCode.SYSTEM_ERROR, "图片保存失败，请稍后重试");
        }

        String url = "/uploads/" + normalizedBiz + "/" + monthDir + "/" + storedFilename;
        return new FileUploadVO(url, storedFilename, originalName, detected.contentType(), (long) bytes.length);
    }

    private String normalizeAndAuthorizeBizType(String bizType, AuthUser currentUser) {
        String normalized = StringUtils.hasText(bizType)
                ? bizType.trim().toLowerCase(Locale.ROOT)
                : "common";
        Set<String> allowedRoles = BIZ_ALLOWED_ROLES.get(normalized);
        if (allowedRoles == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "不支持的上传业务类型");
        }
        String role = currentUser != null && currentUser.getRole() != null
                ? currentUser.getRole().trim().toUpperCase(Locale.ROOT)
                : "";
        if (!allowedRoles.contains(role)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "当前账号角色无权上传该类图片");
        }
        return normalized;
    }

    private String sanitizeOriginalName(String rawName) {
        if (!StringUtils.hasText(rawName)) {
            return "image";
        }
        String normalized = rawName.replace('\\', '/');
        int idx = normalized.lastIndexOf('/');
        String base = idx >= 0 ? normalized.substring(idx + 1) : normalized;
        base = base.trim();
        return base.isEmpty() ? "image" : base;
    }

    private void validateOriginalExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return;
        }
        String ext = filename.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "仅支持上传 JPG、PNG、WEBP、GIF 格式的真实图片");
        }
    }

    private DetectedImage detectAndValidateImage(byte[] bytes) {
        if (bytes.length < 12) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文件内容不是有效的图片");
        }

        // JPEG: FF D8 FF
        if ((bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            verifyReadableByImageIO(bytes);
            return new DetectedImage("jpg", "image/jpeg");
        }

        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if ((bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47
                && bytes[4] == 0x0D && bytes[5] == 0x0A && bytes[6] == 0x1A && bytes[7] == 0x0A) {
            verifyReadableByImageIO(bytes);
            return new DetectedImage("png", "image/png");
        }

        // GIF: GIF87a / GIF89a
        String head6 = new String(bytes, 0, 6, StandardCharsets.US_ASCII);
        if ("GIF87a".equals(head6) || "GIF89a".equals(head6)) {
            verifyReadableByImageIO(bytes);
            return new DetectedImage("gif", "image/gif");
        }

        // WEBP: RIFF....WEBP + VP8 / VP8L / VP8X
        String riff = new String(bytes, 0, 4, StandardCharsets.US_ASCII);
        String webp = new String(bytes, 8, 4, StandardCharsets.US_ASCII);
        if ("RIFF".equals(riff) && "WEBP".equals(webp) && bytes.length >= 16) {
            String chunk = new String(bytes, 12, 4, StandardCharsets.US_ASCII);
            if ("VP8 ".equals(chunk) || "VP8L".equals(chunk) || "VP8X".equals(chunk)) {
                return new DetectedImage("webp", "image/webp");
            }
        }

        throw new BusinessException(ResultCode.BAD_REQUEST, "仅支持上传真实有效的 JPG、PNG、WEBP、GIF 图片（不支持 SVG 或伪造后缀文件）");
    }

    private void verifyReadableByImageIO(byte[] bytes) {
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "图片文件已损坏或内容非法");
            }
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "图片解析失败，请上传正常的图片文件");
        }
    }

    private record DetectedImage(String extension, String contentType) {
    }
}
