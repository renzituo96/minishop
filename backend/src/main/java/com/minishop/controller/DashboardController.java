package com.minishop.controller;

import com.minishop.common.result.Result;
import com.minishop.common.security.RequireAuth;
import com.minishop.common.security.UserContext;
import com.minishop.service.DashboardService;
import com.minishop.vo.DashboardVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/admin")
    @RequireAuth(roles = {"ADMIN"})
    public Result<DashboardVO.AdminDashboardVO> adminDashboard() {
        return Result.success(dashboardService.getAdminDashboard());
    }

    @GetMapping("/seller")
    @RequireAuth(roles = {"SELLER"})
    public Result<DashboardVO.SellerDashboardVO> sellerDashboard() {
        return Result.success(dashboardService.getSellerDashboard(UserContext.requireUserId()));
    }
}
