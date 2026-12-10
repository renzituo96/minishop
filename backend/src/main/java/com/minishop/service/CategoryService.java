package com.minishop.service;

import com.minishop.dto.CategoryDTO;
import com.minishop.vo.CategoryVO;

import java.util.List;

public interface CategoryService {

    Long create(CategoryDTO dto);

    void update(Long id, CategoryDTO dto);

    void delete(Long id);

    CategoryVO getById(Long id);

    List<CategoryVO> list();

    List<CategoryVO> tree();
}
