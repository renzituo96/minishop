package com.minishop.service;

import com.minishop.common.result.PageResult;
import com.minishop.dto.OrderCreateDTO;
import com.minishop.dto.OrderShipDTO;
import com.minishop.vo.OrderVO;

import java.util.List;

public interface OrderService {
    List<OrderVO> create(Long userId, OrderCreateDTO dto);
    void pay(Long userId, List<Long> orderIds, String payMethod);
    void ship(Long sellerUserId, Long orderId, OrderShipDTO dto);
    void confirmReceive(Long userId, Long orderId);
    void cancel(Long userId, String role, Long orderId);
    OrderVO getById(Long userId, String role, Long orderId);
    PageResult<OrderVO> pageBuyer(Long userId, Integer pageNum, Integer pageSize, String status, String keyword);
    PageResult<OrderVO> pageSeller(Long sellerUserId, Integer pageNum, Integer pageSize, String status, String keyword);
    PageResult<OrderVO> pageAdmin(Integer pageNum, Integer pageSize, String status, String keyword);
}
