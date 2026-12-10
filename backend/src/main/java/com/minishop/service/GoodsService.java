package com.minishop.service;

import com.minishop.common.result.PageResult;
import com.minishop.common.security.AuthUser;
import com.minishop.dto.AuditDTO;
import com.minishop.dto.GoodsQueryDTO;
import com.minishop.dto.GoodsSaveDTO;
import com.minishop.vo.GoodsVO;

import java.util.List;

public interface GoodsService {
    Long create(Long sellerUserId, GoodsSaveDTO dto);
    void update(Long sellerUserId, Long goodsId, GoodsSaveDTO dto);
    GoodsVO getById(Long id, AuthUser currentUser);
    PageResult<GoodsVO> pagePublic(GoodsQueryDTO query);
    PageResult<GoodsVO> pageSeller(Long sellerUserId, GoodsQueryDTO query);
    PageResult<GoodsVO> pageAdmin(GoodsQueryDTO query);
    void toggleMarket(Long operatorUserId, String role, Long goodsId, Integer marketEnable);
    void audit(Long goodsId, AuditDTO dto);
    void delete(Long operatorUserId, String role, Long goodsId);
    boolean toggleFavorite(Long userId, Long goodsId);
    List<GoodsVO> listFavorites(Long userId);
}
