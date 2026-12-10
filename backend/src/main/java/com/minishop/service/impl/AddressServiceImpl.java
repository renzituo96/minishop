package com.minishop.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.minishop.common.exception.BusinessException;
import com.minishop.common.result.ResultCode;
import com.minishop.converter.AddressConverter;
import com.minishop.dto.AddressDTO;
import com.minishop.entity.UserAddress;
import com.minishop.mapper.UserAddressMapper;
import com.minishop.service.AddressService;
import com.minishop.vo.AddressVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AddressServiceImpl implements AddressService {

    private final UserAddressMapper addressMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(Long userId, AddressDTO dto) {
        // 1. 若设为默认或当前无任何地址，则自动设为默认并清除原默认
        Long count = addressMapper.selectCount(
                new LambdaQueryWrapper<UserAddress>().eq(UserAddress::getUserId, userId));
        boolean makeDefault = (dto.getIsDefault() != null && dto.getIsDefault() == 1) || (count == null || count == 0);
        if (makeDefault) {
            clearDefault(userId);
        }

        // 2. DTO -> Entity
        UserAddress entity = AddressConverter.toEntity(dto, userId);
        entity.setIsDefault(makeDefault ? 1 : 0);
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());

        // 3. 持久化
        addressMapper.insert(entity);

        // 4. 返回主键
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long userId, Long id, AddressDTO dto) {
        UserAddress entity = requireOwned(userId, id);
        if (dto.getIsDefault() != null && dto.getIsDefault() == 1) {
            clearDefault(userId);
            entity.setIsDefault(1);
        } else if (dto.getIsDefault() != null) {
            entity.setIsDefault(0);
        }
        entity.setReceiverName(dto.getReceiverName().trim());
        entity.setReceiverPhone(dto.getReceiverPhone().trim());
        entity.setProvince(dto.getProvince().trim());
        entity.setCity(dto.getCity().trim());
        entity.setDistrict(dto.getDistrict().trim());
        entity.setDetailAddress(dto.getDetailAddress().trim());
        entity.setTag(dto.getTag());
        entity.setUpdateTime(LocalDateTime.now());
        addressMapper.updateById(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setDefault(Long userId, Long id) {
        UserAddress entity = requireOwned(userId, id);
        clearDefault(userId);
        entity.setIsDefault(1);
        entity.setUpdateTime(LocalDateTime.now());
        addressMapper.updateById(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long userId, Long id) {
        UserAddress target = requireOwned(userId, id);
        boolean wasDefault = target.getIsDefault() != null && target.getIsDefault() == 1;
        addressMapper.deleteById(id);

        if (wasDefault) {
            UserAddress nextDefault = addressMapper.selectOne(
                    new LambdaQueryWrapper<UserAddress>()
                            .eq(UserAddress::getUserId, userId)
                            .orderByDesc(UserAddress::getUpdateTime)
                            .orderByDesc(UserAddress::getId)
                            .last("LIMIT 1"));
            if (nextDefault != null) {
                nextDefault.setIsDefault(1);
                nextDefault.setUpdateTime(LocalDateTime.now());
                addressMapper.updateById(nextDefault);
            }
        }
    }

    @Override
    public List<AddressVO> listMy(Long userId) {
        return addressMapper.selectList(
                        new LambdaQueryWrapper<UserAddress>()
                                .eq(UserAddress::getUserId, userId)
                                .orderByDesc(UserAddress::getIsDefault)
                                .orderByDesc(UserAddress::getUpdateTime))
                .stream()
                .map(AddressConverter::toVO)
                .collect(Collectors.toList());
    }

    private void clearDefault(Long userId) {
        List<UserAddress> defaults = addressMapper.selectList(
                new LambdaQueryWrapper<UserAddress>()
                        .eq(UserAddress::getUserId, userId)
                        .eq(UserAddress::getIsDefault, 1));
        LocalDateTime now = LocalDateTime.now();
        for (UserAddress addr : defaults) {
            addr.setIsDefault(0);
            addr.setUpdateTime(now);
            addressMapper.updateById(addr);
        }
    }

    private UserAddress requireOwned(Long userId, Long id) {
        UserAddress entity = addressMapper.selectById(id);
        if (entity == null || !entity.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.ADDRESS_NOT_FOUND);
        }
        return entity;
    }
}
