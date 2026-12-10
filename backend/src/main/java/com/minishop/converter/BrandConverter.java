package com.minishop.converter;

import com.minishop.dto.BrandDTO;
import com.minishop.entity.Brand;
import com.minishop.vo.BrandVO;
import org.springframework.util.StringUtils;

public final class BrandConverter {

    private BrandConverter() {
    }

    public static Brand toEntity(BrandDTO dto) {
        Brand entity = new Brand();
        entity.setName(dto.getName().trim());
        entity.setLogo(StringUtils.hasText(dto.getLogo()) ? dto.getLogo() : "/images/brands/novatech.jpg");
        entity.setDescription(dto.getDescription());
        entity.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);
        entity.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
        entity.setDeleted(0);
        return entity;
    }

    public static BrandVO toVO(Brand entity) {
        if (entity == null) {
            return null;
        }
        BrandVO vo = new BrandVO();
        vo.setId(entity.getId());
        vo.setName(entity.getName());
        vo.setLogo(entity.getLogo());
        vo.setDescription(entity.getDescription());
        vo.setSortOrder(entity.getSortOrder());
        vo.setStatus(entity.getStatus());
        vo.setCreateTime(entity.getCreateTime());
        return vo;
    }
}
