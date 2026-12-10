package com.minishop.converter;

import com.minishop.dto.UserCreateDTO;
import com.minishop.entity.User;
import com.minishop.vo.UserVO;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;

public final class UserConverter {

    private UserConverter() {
    }

    public static User toEntity(UserCreateDTO dto) {
        User user = new User();
        user.setUsername(dto.getUsername().trim());
        user.setPassword(dto.getPassword());
        user.setNickname(StringUtils.hasText(dto.getNickname()) ? dto.getNickname().trim() : dto.getUsername().trim());
        user.setRole(StringUtils.hasText(dto.getRole()) ? dto.getRole().trim().toUpperCase() : "BUYER");
        user.setPhone(dto.getPhone());
        user.setEmail(dto.getEmail());
        user.setAvatar(StringUtils.hasText(dto.getAvatar()) ? dto.getAvatar() : "/images/avatars/buyer1.jpg");
        user.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
        user.setBalance(BigDecimal.ZERO);
        user.setPoints(0);
        user.setTokenVersion(0);
        user.setDeleted(0);
        return user;
    }

    public static UserVO toVO(User user) {
        if (user == null) {
            return null;
        }
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setRole(user.getRole());
        vo.setPhone(user.getPhone());
        vo.setEmail(user.getEmail());
        vo.setAvatar(user.getAvatar());
        vo.setStatus(user.getStatus());
        vo.setBalance(user.getBalance());
        vo.setPoints(user.getPoints());
        vo.setCreateTime(user.getCreateTime());
        vo.setUpdateTime(user.getUpdateTime());
        return vo;
    }
}
