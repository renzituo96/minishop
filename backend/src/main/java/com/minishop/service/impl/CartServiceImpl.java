package com.minishop.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.minishop.common.exception.BusinessException;
import com.minishop.common.result.ResultCode;
import com.minishop.dto.CartAddDTO;
import com.minishop.entity.CartItem;
import com.minishop.entity.Goods;
import com.minishop.entity.GoodsSku;
import com.minishop.entity.Shop;
import com.minishop.mapper.CartItemMapper;
import com.minishop.mapper.GoodsMapper;
import com.minishop.mapper.GoodsSkuMapper;
import com.minishop.mapper.ShopMapper;
import com.minishop.service.CartService;
import com.minishop.vo.CartVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartItemMapper cartItemMapper;
    private final GoodsMapper goodsMapper;
    private final GoodsSkuMapper goodsSkuMapper;
    private final ShopMapper shopMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(Long userId, CartAddDTO dto) {
        // 1. 业务校验：商品存在、在售已过审、店铺营业、规格有效且库存充足
        Goods goods = goodsMapper.selectById(dto.getGoodsId());
        if (goods == null) {
            throw new BusinessException(ResultCode.GOODS_NOT_FOUND);
        }
        if (goods.getMarketEnable() == null || goods.getMarketEnable() == 0
                || !"APPROVED".equalsIgnoreCase(goods.getAuditStatus())) {
            throw new BusinessException(ResultCode.GOODS_OFF_SHELF);
        }
        Shop shop = shopMapper.selectById(goods.getShopId());
        if (shop == null || shop.getStatus() == null || shop.getStatus() != 1
                || !"APPROVED".equalsIgnoreCase(shop.getAuditStatus())) {
            throw new BusinessException(ResultCode.SHOP_NOT_APPROVED);
        }
        GoodsSku sku = goodsSkuMapper.selectById(dto.getSkuId());
        if (sku == null || !sku.getGoodsId().equals(goods.getId())) {
            throw new BusinessException(ResultCode.SKU_NOT_FOUND);
        }

        // 2. 若已在购物车则叠加数量
        CartItem existing = cartItemMapper.selectOne(
                new LambdaQueryWrapper<CartItem>()
                        .eq(CartItem::getUserId, userId)
                        .eq(CartItem::getSkuId, dto.getSkuId()));
        int targetQty = dto.getQuantity() + (existing != null ? existing.getQuantity() : 0);
        if (targetQty > sku.getStock()) {
            throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH);
        }

        LocalDateTime now = LocalDateTime.now();
        if (existing != null) {
            existing.setQuantity(targetQty);
            existing.setChecked(1);
            existing.setUpdateTime(now);
            cartItemMapper.updateById(existing);
            return existing.getId();
        }

        // 3. 持久化新增记录
        CartItem item = new CartItem();
        item.setUserId(userId);
        item.setShopId(goods.getShopId());
        item.setGoodsId(goods.getId());
        item.setSkuId(sku.getId());
        item.setQuantity(dto.getQuantity());
        item.setChecked(1);
        item.setCreateTime(now);
        item.setUpdateTime(now);
        item.setDeleted(0);
        cartItemMapper.insert(item);
        return item.getId();
    }

    @Override
    public CartVO getMyCart(Long userId) {
        CartVO cartVO = new CartVO();
        List<CartItem> items = cartItemMapper.selectList(
                new LambdaQueryWrapper<CartItem>()
                        .eq(CartItem::getUserId, userId)
                        .orderByDesc(CartItem::getUpdateTime));
        if (items.isEmpty()) {
            cartVO.setTotalCount(0);
            cartVO.setCheckedCount(0);
            cartVO.setInvalidCount(0);
            cartVO.setCheckedAmount(BigDecimal.ZERO);
            return cartVO;
        }

        Map<Long, Shop> shopMap = shopMapper.selectList(null).stream()
                .collect(Collectors.toMap(Shop::getId, s -> s, (a, b) -> a));
        Map<Long, Goods> goodsMap = goodsMapper.selectBatchIds(
                        items.stream().map(CartItem::getGoodsId).distinct().collect(Collectors.toList()))
                .stream().collect(Collectors.toMap(Goods::getId, g -> g, (a, b) -> a));
        Map<Long, GoodsSku> skuMap = goodsSkuMapper.selectBatchIds(
                        items.stream().map(CartItem::getSkuId).distinct().collect(Collectors.toList()))
                .stream().collect(Collectors.toMap(GoodsSku::getId, s -> s, (a, b) -> a));

        Map<Long, CartVO.ShopCartGroup> groupMap = new LinkedHashMap<>();
        Map<Long, Boolean> groupHasValid = new HashMap<>();
        int totalCount = 0;
        int checkedCount = 0;
        int invalidCount = 0;
        BigDecimal checkedAmount = BigDecimal.ZERO;

        for (CartItem ci : items) {
            Shop shop = shopMap.get(ci.getShopId());
            Goods goods = goodsMap.get(ci.getGoodsId());
            GoodsSku sku = skuMap.get(ci.getSkuId());
            String shopName = shop != null ? shop.getShopName() : "未知店铺";

            String invalidReason = resolveInvalidReason(shop, goods, sku, ci.getQuantity());
            boolean valid = (invalidReason == null);

            CartVO.CartItemVO vo = new CartVO.CartItemVO();
            vo.setId(ci.getId());
            vo.setShopId(ci.getShopId());
            vo.setShopName(shopName);
            vo.setGoodsId(ci.getGoodsId());
            vo.setSkuId(ci.getSkuId());
            vo.setGoodsName(goods != null ? goods.getName() : "该商品已失效");
            vo.setGoodsImage(sku != null && sku.getImage() != null
                    ? sku.getImage()
                    : (goods != null ? goods.getMainImage() : "/images/products/phone.jpg"));
            vo.setSpecText(sku != null ? sku.getSpecText() : "原规格已下架或变更");
            BigDecimal price = sku != null && sku.getPrice() != null
                    ? sku.getPrice()
                    : (goods != null && goods.getPrice() != null ? goods.getPrice() : BigDecimal.ZERO);
            vo.setPrice(price);
            vo.setStock(sku != null && sku.getStock() != null ? sku.getStock() : 0);
            vo.setQuantity(ci.getQuantity());
            vo.setValid(valid);
            vo.setInvalidReason(invalidReason);
            vo.setChecked(valid && ci.getChecked() != null && ci.getChecked() == 1 ? 1 : 0);
            vo.setSubtotal(valid ? price.multiply(BigDecimal.valueOf(ci.getQuantity())) : BigDecimal.ZERO);

            totalCount += ci.getQuantity();
            if (!valid) {
                invalidCount++;
            } else if (vo.getChecked() == 1) {
                checkedCount += ci.getQuantity();
                checkedAmount = checkedAmount.add(vo.getSubtotal());
            }

            CartVO.ShopCartGroup group = groupMap.computeIfAbsent(ci.getShopId(), k -> {
                CartVO.ShopCartGroup g = new CartVO.ShopCartGroup();
                g.setShopId(k);
                g.setShopName(shopName);
                g.setAllChecked(true);
                return g;
            });
            if (valid) {
                groupHasValid.put(ci.getShopId(), true);
                if (vo.getChecked() == 0) {
                    group.setAllChecked(false);
                }
            }
            group.getItems().add(vo);
        }

        for (Map.Entry<Long, CartVO.ShopCartGroup> entry : groupMap.entrySet()) {
            if (!Boolean.TRUE.equals(groupHasValid.get(entry.getKey()))) {
                entry.getValue().setAllChecked(false);
            }
        }

        cartVO.setShopGroups(new ArrayList<>(groupMap.values()));
        cartVO.setTotalCount(totalCount);
        cartVO.setCheckedCount(checkedCount);
        cartVO.setInvalidCount(invalidCount);
        cartVO.setCheckedAmount(checkedAmount);
        return cartVO;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateQuantity(Long userId, Long cartItemId, Integer quantity) {
        if (quantity == null || quantity < 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "数量不能小于1");
        }
        CartItem item = requireOwnedItem(userId, cartItemId);
        Goods goods = goodsMapper.selectById(item.getGoodsId());
        if (goods == null) {
            throw new BusinessException(ResultCode.GOODS_NOT_FOUND);
        }
        if (goods.getMarketEnable() == null || goods.getMarketEnable() == 0
                || !"APPROVED".equalsIgnoreCase(goods.getAuditStatus())) {
            throw new BusinessException(ResultCode.GOODS_OFF_SHELF);
        }
        Shop shop = shopMapper.selectById(goods.getShopId());
        if (shop == null || shop.getStatus() == null || shop.getStatus() != 1
                || !"APPROVED".equalsIgnoreCase(shop.getAuditStatus())) {
            throw new BusinessException(ResultCode.SHOP_NOT_APPROVED);
        }
        GoodsSku sku = goodsSkuMapper.selectById(item.getSkuId());
        if (sku == null) {
            throw new BusinessException(ResultCode.SKU_NOT_FOUND);
        }
        if (quantity > sku.getStock()) {
            throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH);
        }
        item.setQuantity(quantity);
        item.setUpdateTime(LocalDateTime.now());
        cartItemMapper.updateById(item);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateChecked(Long userId, Long cartItemId, Integer checked) {
        CartItem item = requireOwnedItem(userId, cartItemId);
        int flag = checked != null && checked == 1 ? 1 : 0;
        if (flag == 1) {
            Shop shop = shopMapper.selectById(item.getShopId());
            Goods goods = goodsMapper.selectById(item.getGoodsId());
            GoodsSku sku = goodsSkuMapper.selectById(item.getSkuId());
            String reason = resolveInvalidReason(shop, goods, sku, item.getQuantity());
            if (reason != null) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "该商品暂不可结算：" + reason);
            }
        }
        item.setChecked(flag);
        item.setUpdateTime(LocalDateTime.now());
        cartItemMapper.updateById(item);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void checkAll(Long userId, Integer checked) {
        List<CartItem> items = cartItemMapper.selectList(
                new LambdaQueryWrapper<CartItem>().eq(CartItem::getUserId, userId));
        int flag = (checked != null && checked == 1) ? 1 : 0;
        LocalDateTime now = LocalDateTime.now();
        for (CartItem item : items) {
            int nextFlag = flag;
            if (flag == 1) {
                Shop shop = shopMapper.selectById(item.getShopId());
                Goods goods = goodsMapper.selectById(item.getGoodsId());
                GoodsSku sku = goodsSkuMapper.selectById(item.getSkuId());
                if (resolveInvalidReason(shop, goods, sku, item.getQuantity()) != null) {
                    nextFlag = 0;
                }
            }
            item.setChecked(nextFlag);
            item.setUpdateTime(now);
            cartItemMapper.updateById(item);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long userId, Long cartItemId) {
        requireOwnedItem(userId, cartItemId);
        cartItemMapper.deleteById(cartItemId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearChecked(Long userId) {
        cartItemMapper.delete(new LambdaQueryWrapper<CartItem>()
                .eq(CartItem::getUserId, userId)
                .eq(CartItem::getChecked, 1));
    }

    private String resolveInvalidReason(Shop shop, Goods goods, GoodsSku sku, int quantity) {
        if (shop == null || shop.getStatus() == null || shop.getStatus() != 1
                || !"APPROVED".equalsIgnoreCase(shop.getAuditStatus())) {
            return "店铺已关闭或未营业";
        }
        if (goods == null || goods.getMarketEnable() == null || goods.getMarketEnable() != 1
                || !"APPROVED".equalsIgnoreCase(goods.getAuditStatus())) {
            return "商品已下架或失效";
        }
        if (sku == null) {
            return "商品规格已变更或失效";
        }
        if (sku.getStock() == null || sku.getStock() <= 0) {
            return "商品已售罄";
        }
        if (sku.getStock() < quantity) {
            return "库存不足（仅剩 " + sku.getStock() + " 件）";
        }
        return null;
    }

    private CartItem requireOwnedItem(Long userId, Long cartItemId) {
        CartItem item = cartItemMapper.selectById(cartItemId);
        if (item == null || !item.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.CART_ITEM_NOT_FOUND);
        }
        return item;
    }
}
