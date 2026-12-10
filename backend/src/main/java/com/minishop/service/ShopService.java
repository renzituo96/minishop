package com.minishop.service;

import com.minishop.common.security.AuthUser;
import com.minishop.dto.AuditDTO;
import com.minishop.dto.ShopCreateDTO;
import com.minishop.vo.ShopVO;

import java.util.List;

public interface ShopService {

    Long apply(Long ownerUserId, ShopCreateDTO dto);

    ShopVO getById(Long id, AuthUser currentUser);

    ShopVO getByOwnerUserId(Long ownerUserId);

    List<ShopVO> listPublic(String keyword);

    List<ShopVO> listAdmin(String keyword, String auditStatus);

    ShopVO updateMyShop(Long ownerUserId, ShopCreateDTO dto);

    void audit(Long id, AuditDTO dto);

    void updateStatus(Long id, Integer status);
}
