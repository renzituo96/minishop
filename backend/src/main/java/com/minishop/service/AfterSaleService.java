package com.minishop.service;

import com.minishop.dto.AfterSaleApplyDTO;
import com.minishop.dto.AuditDTO;
import com.minishop.vo.AfterSaleVO;

import java.util.List;

public interface AfterSaleService {
    Long apply(Long userId, AfterSaleApplyDTO dto);
    void handle(Long operatorUserId, String role, Long id, AuditDTO dto);
    List<AfterSaleVO> listBuyer(Long userId);
    List<AfterSaleVO> listSeller(Long sellerUserId);
    List<AfterSaleVO> listAdmin(String status);
}
