package com.minishop.service;

import com.minishop.common.result.PageResult;
import com.minishop.dto.LoginDTO;
import com.minishop.dto.UserCreateDTO;
import com.minishop.dto.UserUpdateDTO;
import com.minishop.vo.LoginVO;
import com.minishop.vo.UserVO;

import java.math.BigDecimal;
import java.util.List;

public interface UserService {

    Long create(UserCreateDTO dto);

    UserVO getById(Long id);

    List<UserVO> list();

    PageResult<UserVO> page(Integer pageNum, Integer pageSize, String keyword, String role);

    LoginVO login(LoginDTO dto);

    LoginVO register(UserCreateDTO dto);

    UserVO updateProfile(Long userId, UserUpdateDTO dto);

    void updateStatus(Long id, Integer status);

    void recharge(Long userId, BigDecimal amount);

    void deleteById(Long id);
}
