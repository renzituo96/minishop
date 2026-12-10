package com.minishop.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.minishop.common.exception.BusinessException;
import com.minishop.common.result.ResultCode;
import com.minishop.converter.CategoryConverter;
import com.minishop.dto.CategoryDTO;
import com.minishop.entity.Category;
import com.minishop.entity.Goods;
import com.minishop.mapper.CategoryMapper;
import com.minishop.mapper.GoodsMapper;
import com.minishop.service.CategoryService;
import com.minishop.vo.CategoryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryMapper categoryMapper;
    private final GoodsMapper goodsMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(CategoryDTO dto) {
        // 1. 业务校验：同级分类名称是否重复
        Long parentId = dto.getParentId() != null ? dto.getParentId() : 0L;
        if (parentId != 0L && categoryMapper.selectById(parentId) == null) {
            throw new BusinessException(ResultCode.CATEGORY_NOT_FOUND, "父分类不存在");
        }
        Long count = categoryMapper.selectCount(
                new LambdaQueryWrapper<Category>()
                        .eq(Category::getParentId, parentId)
                        .eq(Category::getName, dto.getName().trim()));
        if (count != null && count > 0) {
            throw new BusinessException(ResultCode.CATEGORY_NAME_EXISTS);
        }

        // 2. DTO -> Entity
        Category entity = CategoryConverter.toEntity(dto);
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());

        // 3. 持久化
        categoryMapper.insert(entity);

        // 4. 返回主键
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, CategoryDTO dto) {
        Category entity = categoryMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.CATEGORY_NOT_FOUND);
        }
        Long parentId = dto.getParentId() != null ? dto.getParentId() : 0L;
        if (id.equals(parentId)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "不能将分类设为自己的父分类");
        }
        if (parentId != 0L) {
            Category parent = categoryMapper.selectById(parentId);
            if (parent == null) {
                throw new BusinessException(ResultCode.CATEGORY_NOT_FOUND, "父分类不存在");
            }
            Long cursor = parent.getParentId();
            while (cursor != null && cursor != 0L) {
                if (id.equals(cursor)) {
                    throw new BusinessException(ResultCode.BAD_REQUEST, "不能将分类移动到其子分类下");
                }
                Category ancestor = categoryMapper.selectById(cursor);
                cursor = ancestor != null ? ancestor.getParentId() : null;
            }
        }
        String name = dto.getName().trim();
        Long dupCount = categoryMapper.selectCount(
                new LambdaQueryWrapper<Category>()
                        .eq(Category::getParentId, parentId)
                        .eq(Category::getName, name)
                        .ne(Category::getId, id));
        if (dupCount != null && dupCount > 0) {
            throw new BusinessException(ResultCode.CATEGORY_NAME_EXISTS);
        }

        entity.setParentId(parentId);
        entity.setName(name);
        entity.setIcon(dto.getIcon());
        if (dto.getSortOrder() != null) {
            entity.setSortOrder(dto.getSortOrder());
        }
        if (dto.getStatus() != null) {
            entity.setStatus(dto.getStatus());
        }
        entity.setUpdateTime(LocalDateTime.now());
        categoryMapper.updateById(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Category entity = categoryMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.CATEGORY_NOT_FOUND);
        }
        Long childCount = categoryMapper.selectCount(
                new LambdaQueryWrapper<Category>().eq(Category::getParentId, id));
        if (childCount != null && childCount > 0) {
            throw new BusinessException(ResultCode.CATEGORY_HAS_CHILDREN);
        }
        Long goodsCount = goodsMapper.selectCount(
                new LambdaQueryWrapper<Goods>().eq(Goods::getCategoryId, id));
        if (goodsCount != null && goodsCount > 0) {
            throw new BusinessException(ResultCode.CATEGORY_IN_USE);
        }
        categoryMapper.deleteById(id);
    }

    @Override
    public CategoryVO getById(Long id) {
        Category entity = categoryMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException(ResultCode.CATEGORY_NOT_FOUND);
        }
        return CategoryConverter.toVO(entity);
    }

    @Override
    public List<CategoryVO> list() {
        return categoryMapper.selectList(
                        new LambdaQueryWrapper<Category>()
                                .orderByAsc(Category::getSortOrder)
                                .orderByAsc(Category::getId))
                .stream()
                .map(CategoryConverter::toVO)
                .collect(Collectors.toList());
    }

    @Override
    public List<CategoryVO> tree() {
        List<CategoryVO> all = list();
        Map<Long, CategoryVO> map = new LinkedHashMap<>();
        for (CategoryVO vo : all) {
            map.put(vo.getId(), vo);
        }
        List<CategoryVO> roots = new ArrayList<>();
        for (CategoryVO vo : all) {
            if (vo.getParentId() == null || vo.getParentId() == 0L) {
                roots.add(vo);
            } else {
                CategoryVO parent = map.get(vo.getParentId());
                if (parent != null) {
                    parent.getChildren().add(vo);
                } else {
                    roots.add(vo);
                }
            }
        }
        return roots;
    }
}
