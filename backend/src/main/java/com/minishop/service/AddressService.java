package com.minishop.service;

import com.minishop.dto.AddressDTO;
import com.minishop.vo.AddressVO;

import java.util.List;

public interface AddressService {
    Long create(Long userId, AddressDTO dto);
    void update(Long userId, Long id, AddressDTO dto);
    void setDefault(Long userId, Long id);
    void delete(Long userId, Long id);
    List<AddressVO> listMy(Long userId);
}
