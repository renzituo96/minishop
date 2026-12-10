package com.minishop.service;

import com.minishop.vo.DashboardVO;

public interface DashboardService {
    DashboardVO.AdminDashboardVO getAdminDashboard();
    DashboardVO.SellerDashboardVO getSellerDashboard(Long sellerUserId);
}
