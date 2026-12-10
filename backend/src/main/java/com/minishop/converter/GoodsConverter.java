package com.minishop.converter;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.minishop.common.security.HtmlSanitizer;
import com.minishop.dto.GoodsSaveDTO;
import com.minishop.entity.Goods;
import com.minishop.entity.GoodsSku;
import com.minishop.vo.GoodsSkuVO;
import com.minishop.vo.GoodsVO;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class GoodsConverter {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private GoodsConverter() {
    }

    public static Goods toEntity(GoodsSaveDTO dto, Long shopId) {
        Goods goods = new Goods();
        goods.setShopId(shopId);
        goods.setCategoryId(dto.getCategoryId());
        goods.setBrandId(dto.getBrandId());
        goods.setName(dto.getName().trim());
        goods.setSubtitle(dto.getSubtitle());
        goods.setMainImage(StringUtils.hasText(dto.getMainImage()) ? dto.getMainImage() : "/images/products/phone.jpg");
        goods.setGalleryImages(serializeGallery(dto.getGalleryImages(), goods.getMainImage()));
        String sanitizedDetail = HtmlSanitizer.sanitize(dto.getDetailHtml());
        goods.setDetailHtml(StringUtils.hasText(sanitizedDetail) ? sanitizedDetail : "<p>精选品质好物，官方正品保障。</p>");
        goods.setPrice(dto.getPrice());
        goods.setOriginalPrice(dto.getOriginalPrice() != null ? dto.getOriginalPrice() : dto.getPrice());
        goods.setStock(dto.getStock() != null ? dto.getStock() : 0);
        goods.setSalesCount(0);
        goods.setMarketEnable(dto.getMarketEnable() != null ? dto.getMarketEnable() : 1);
        goods.setAuditStatus("PENDING");
        goods.setIsHot(dto.getIsHot() != null ? dto.getIsHot() : 0);
        goods.setIsNew(dto.getIsNew() != null ? dto.getIsNew() : 1);
        goods.setDeleted(0);
        return goods;
    }

    public static GoodsSku toSkuEntity(GoodsSaveDTO.SkuSaveDTO dto, Long goodsId, String fallbackImage) {
        GoodsSku sku = new GoodsSku();
        sku.setGoodsId(goodsId);
        sku.setSkuCode(StringUtils.hasText(dto.getSkuCode())
                ? dto.getSkuCode().trim()
                : "SKU-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        sku.setSpecText(dto.getSpecText().trim());
        sku.setSpecJson(dto.getSpecJson());
        sku.setImage(StringUtils.hasText(dto.getImage()) ? dto.getImage() : fallbackImage);
        sku.setPrice(dto.getPrice());
        sku.setOriginalPrice(dto.getOriginalPrice() != null ? dto.getOriginalPrice() : dto.getPrice());
        sku.setStock(dto.getStock());
        sku.setDeleted(0);
        return sku;
    }

    public static GoodsSkuVO toSkuVO(GoodsSku sku) {
        if (sku == null) {
            return null;
        }
        GoodsSkuVO vo = new GoodsSkuVO();
        vo.setId(sku.getId());
        vo.setGoodsId(sku.getGoodsId());
        vo.setSkuCode(sku.getSkuCode());
        vo.setSpecText(sku.getSpecText());
        vo.setSpecJson(sku.getSpecJson());
        vo.setImage(sku.getImage());
        vo.setPrice(sku.getPrice());
        vo.setOriginalPrice(sku.getOriginalPrice());
        vo.setStock(sku.getStock());
        return vo;
    }

    public static GoodsVO toVO(Goods goods) {
        if (goods == null) {
            return null;
        }
        GoodsVO vo = new GoodsVO();
        vo.setId(goods.getId());
        vo.setShopId(goods.getShopId());
        vo.setCategoryId(goods.getCategoryId());
        vo.setBrandId(goods.getBrandId());
        vo.setName(goods.getName());
        vo.setSubtitle(goods.getSubtitle());
        vo.setMainImage(goods.getMainImage());
        vo.setGalleryImages(parseGallery(goods.getGalleryImages(), goods.getMainImage()));
        vo.setDetailHtml(HtmlSanitizer.sanitize(goods.getDetailHtml()));
        vo.setPrice(goods.getPrice() != null ? goods.getPrice() : BigDecimal.ZERO);
        vo.setOriginalPrice(goods.getOriginalPrice());
        vo.setStock(goods.getStock());
        vo.setSalesCount(goods.getSalesCount());
        vo.setMarketEnable(goods.getMarketEnable());
        vo.setAuditStatus(goods.getAuditStatus());
        vo.setAuditRemark(goods.getAuditRemark());
        vo.setIsHot(goods.getIsHot());
        vo.setIsNew(goods.getIsNew());
        vo.setCreateTime(goods.getCreateTime());
        vo.setUpdateTime(goods.getUpdateTime());
        return vo;
    }

    public static String serializeGallery(List<String> images, String fallback) {
        List<String> list = (images != null && !images.isEmpty())
                ? images
                : Collections.singletonList(fallback);
        try {
            return OBJECT_MAPPER.writeValueAsString(list);
        } catch (Exception e) {
            return "[]";
        }
    }

    private static List<String> parseGallery(String json, String fallback) {
        if (StringUtils.hasText(json)) {
            try {
                List<String> list = OBJECT_MAPPER.readValue(json, new TypeReference<List<String>>() {});
                if (list != null && !list.isEmpty()) {
                    return list;
                }
            } catch (Exception ignored) {
            }
        }
        List<String> result = new ArrayList<>();
        if (StringUtils.hasText(fallback)) {
            result.add(fallback);
        }
        return result;
    }
}
