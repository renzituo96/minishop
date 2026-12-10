package com.minishop.converter;

import com.minishop.dto.AddressDTO;
import com.minishop.entity.UserAddress;
import com.minishop.vo.AddressVO;

public final class AddressConverter {

    private AddressConverter() {
    }

    public static UserAddress toEntity(AddressDTO dto, Long userId) {
        UserAddress entity = new UserAddress();
        entity.setUserId(userId);
        entity.setReceiverName(dto.getReceiverName().trim());
        entity.setReceiverPhone(dto.getReceiverPhone().trim());
        entity.setProvince(dto.getProvince().trim());
        entity.setCity(dto.getCity().trim());
        entity.setDistrict(dto.getDistrict().trim());
        entity.setDetailAddress(dto.getDetailAddress().trim());
        entity.setTag(dto.getTag());
        entity.setIsDefault(dto.getIsDefault() != null ? dto.getIsDefault() : 0);
        entity.setDeleted(0);
        return entity;
    }

    public static AddressVO toVO(UserAddress entity) {
        if (entity == null) return null;
        AddressVO vo = new AddressVO();
        vo.setId(entity.getId());
        vo.setUserId(entity.getUserId());
        vo.setReceiverName(entity.getReceiverName());
        vo.setReceiverPhone(entity.getReceiverPhone());
        vo.setProvince(entity.getProvince());
        vo.setCity(entity.getCity());
        vo.setDistrict(entity.getDistrict());
        vo.setDetailAddress(entity.getDetailAddress());
        vo.setFullAddress(entity.getProvince() + entity.getCity() + entity.getDistrict() + entity.getDetailAddress());
        vo.setTag(entity.getTag());
        vo.setIsDefault(entity.getIsDefault());
        return vo;
    }
}
