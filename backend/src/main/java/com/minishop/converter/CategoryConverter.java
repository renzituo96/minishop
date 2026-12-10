package com.minishop.converter;

import com.minishop.dto.CategoryDTO;
import com.minishop.entity.Category;
import com.minishop.vo.CategoryVO;

public final class CategoryConverter {

    private CategoryConverter() {
    }

    public static Category toEntity(CategoryDTO dto) {
        Category entity = new Category();
        entity.setParentId(dto.getParentId() != null ? dto.getParentId() : 0L);
        entity.setName(dto.getName().trim());
        entity.setIcon(dto.getIcon());
        entity.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);
        entity.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
        entity.setDeleted(0);
        return entity;
    }

    public static CategoryVO toVO(Category entity) {
        if (entity == null) {
            return null;
        }
        CategoryVO vo = new CategoryVO();
        vo.setId(entity.getId());
        vo.setParentId(entity.getParentId());
        vo.setName(entity.getName());
        vo.setIcon(entity.getIcon());
        vo.setSortOrder(entity.getSortOrder());
        vo.setStatus(entity.getStatus());
        vo.setCreateTime(entity.getCreateTime());
        return vo;
    }
}
