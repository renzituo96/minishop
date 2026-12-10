package com.minishop.converter;

import com.minishop.dto.ShopCreateDTO;
import com.minishop.entity.Shop;
import com.minishop.vo.ShopVO;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;

public final class ShopConverter {

    private ShopConverter() {
    }

    public static Shop toEntity(ShopCreateDTO dto, Long ownerUserId) {
        Shop shop = new Shop();
        shop.setOwnerUserId(ownerUserId);
        shop.setShopName(dto.getShopName().trim());
        shop.setLogo(StringUtils.hasText(dto.getLogo()) ? dto.getLogo() : "/images/shops/digital-shop.jpg");
        shop.setDescription(dto.getDescription());
        shop.setContactPhone(dto.getContactPhone());
        shop.setProvince(dto.getProvince());
        shop.setCity(dto.getCity());
        shop.setAddress(dto.getAddress());
        shop.setSelfOperated(0);
        shop.setAuditStatus("PENDING");
        shop.setStatus(1);
        shop.setDescriptionScore(new BigDecimal("4.9"));
        shop.setServiceScore(new BigDecimal("4.9"));
        shop.setDeliveryScore(new BigDecimal("4.9"));
        shop.setDeleted(0);
        return shop;
    }

    public static ShopVO toVO(Shop shop) {
        if (shop == null) {
            return null;
        }
        ShopVO vo = new ShopVO();
        vo.setId(shop.getId());
        vo.setOwnerUserId(shop.getOwnerUserId());
        vo.setShopName(shop.getShopName());
        vo.setLogo(shop.getLogo());
        vo.setDescription(shop.getDescription());
        vo.setContactPhone(shop.getContactPhone());
        vo.setProvince(shop.getProvince());
        vo.setCity(shop.getCity());
        vo.setAddress(shop.getAddress());
        vo.setSelfOperated(shop.getSelfOperated());
        vo.setAuditStatus(shop.getAuditStatus());
        vo.setAuditRemark(shop.getAuditRemark());
        vo.setStatus(shop.getStatus());
        vo.setDescriptionScore(shop.getDescriptionScore());
        vo.setServiceScore(shop.getServiceScore());
        vo.setDeliveryScore(shop.getDeliveryScore());
        vo.setCreateTime(shop.getCreateTime());
        return vo;
    }
}
