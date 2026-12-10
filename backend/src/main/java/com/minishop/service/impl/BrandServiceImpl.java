package com.minishop.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.minishop.common.exception.BusinessException;
import com.minishop.common.result.ResultCode;
import com.minishop.converter.BrandConverter;
import com.minishop.dto.BrandDTO;
import com.minishop.entity.Brand;
import com.minishop.mapper.BrandMapper;
import com.minishop.service.BrandService;
import com.minishop.vo.BrandVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BrandServiceImpl implements BrandService {

    private final BrandMapper brandMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(BrandDTO dto) {
        // 1. 业务校验：品牌名唯一
        Long count = brandMapper.selectCount(
                new LambdaQueryWrapper<Brand>().eq(Brand::getName, dto.getName().trim()));
        if (count != null && count > 0) {
            throw new BusinessException(ResultCode.BRAND_NAME_EXISTS);
        }

        // 2. DTO -> Entity
        Brand entity = BrandConverter.toEntity(dto);
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());

        // 3. 持久化
        brandMapper.insert(entity);

        // 4. 返回主键
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, BrandDTO dto) {
        Brand entity = brandMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.BRAND_NOT_FOUND);
        }
        String name = dto.getName().trim();
        Long dupCount = brandMapper.selectCount(
                new LambdaQueryWrapper<Brand>()
                        .eq(Brand::getName, name)
                        .ne(Brand::getId, id));
        if (dupCount != null && dupCount > 0) {
            throw new BusinessException(ResultCode.BRAND_NAME_EXISTS);
        }
        entity.setName(name);
        if (StringUtils.hasText(dto.getLogo())) {
            entity.setLogo(dto.getLogo());
        }
        entity.setDescription(dto.getDescription());
        if (dto.getSortOrder() != null) {
            entity.setSortOrder(dto.getSortOrder());
        }
        if (dto.getStatus() != null) {
            entity.setStatus(dto.getStatus());
        }
        entity.setUpdateTime(LocalDateTime.now());
        brandMapper.updateById(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Brand entity = brandMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.BRAND_NOT_FOUND);
        }
        brandMapper.deleteById(id);
    }

    @Override
    public BrandVO getById(Long id) {
        Brand entity = brandMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.BRAND_NOT_FOUND);
        }
        return BrandConverter.toVO(entity);
    }

    @Override
    public List<BrandVO> list(String keyword) {
        LambdaQueryWrapper<Brand> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Brand::getName, keyword.trim());
        }
        wrapper.orderByAsc(Brand::getSortOrder).orderByAsc(Brand::getId);
        return brandMapper.selectList(wrapper).stream()
                .map(BrandConverter::toVO)
                .collect(Collectors.toList());
    }
}
