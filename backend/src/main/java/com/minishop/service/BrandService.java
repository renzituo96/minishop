package com.minishop.service;

import com.minishop.dto.BrandDTO;
import com.minishop.vo.BrandVO;

import java.util.List;

public interface BrandService {

    Long create(BrandDTO dto);

    void update(Long id, BrandDTO dto);

    void delete(Long id);

    BrandVO getById(Long id);

    List<BrandVO> list(String keyword);
}
