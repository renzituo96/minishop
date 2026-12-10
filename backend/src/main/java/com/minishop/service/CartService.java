package com.minishop.service;

import com.minishop.dto.CartAddDTO;
import com.minishop.vo.CartVO;

public interface CartService {
    Long add(Long userId, CartAddDTO dto);
    CartVO getMyCart(Long userId);
    void updateQuantity(Long userId, Long cartItemId, Integer quantity);
    void updateChecked(Long userId, Long cartItemId, Integer checked);
    void checkAll(Long userId, Integer checked);
    void delete(Long userId, Long cartItemId);
    void clearChecked(Long userId);
}
