package com.minishop.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.minishop.common.exception.BusinessException;
import com.minishop.common.result.PageResult;
import com.minishop.common.result.ResultCode;
import com.minishop.common.security.AuthUser;
import com.minishop.common.security.HtmlSanitizer;
import com.minishop.converter.GoodsConverter;
import com.minishop.converter.ShopConverter;
import com.minishop.dto.AuditDTO;
import com.minishop.dto.GoodsQueryDTO;
import com.minishop.dto.GoodsSaveDTO;
import com.minishop.entity.*;
import com.minishop.mapper.*;
import com.minishop.service.GoodsService;
import com.minishop.vo.GoodsSkuVO;
import com.minishop.vo.GoodsVO;
import com.minishop.vo.ShopVO;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GoodsServiceImpl implements GoodsService {

    private final GoodsMapper goodsMapper;
    private final GoodsSkuMapper goodsSkuMapper;
    private final ShopMapper shopMapper;
    private final CategoryMapper categoryMapper;
    private final BrandMapper brandMapper;
    private final UserFavoriteMapper userFavoriteMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(Long sellerUserId, GoodsSaveDTO dto) {
        // 1. 业务校验：店铺已过审且分类存在
        Shop shop = requireSellerShop(sellerUserId);
        if (!"APPROVED".equalsIgnoreCase(shop.getAuditStatus()) || shop.getStatus() == null || shop.getStatus() == 0) {
            throw new BusinessException(ResultCode.SHOP_NOT_APPROVED);
        }
        if (categoryMapper.selectById(dto.getCategoryId()) == null) {
            throw new BusinessException(ResultCode.CATEGORY_NOT_FOUND);
        }

        // 2. DTO -> Entity
        Goods goods = GoodsConverter.toEntity(dto, shop.getId());
        syncPriceAndStock(goods, dto);
        if (shop.getSelfOperated() != null && shop.getSelfOperated() == 1) {
            goods.setAuditStatus("APPROVED");
        }
        goods.setCreateTime(LocalDateTime.now());
        goods.setUpdateTime(LocalDateTime.now());

        // 3. 持久化商品与 SKU
        goodsMapper.insert(goods);
        persistSkus(goods, dto.getSkus());

        // 4. 返回主键
        return goods.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long sellerUserId, Long goodsId, GoodsSaveDTO dto) {
        Shop shop = requireSellerShop(sellerUserId);
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null) {
            throw new BusinessException(ResultCode.GOODS_NOT_FOUND);
        }
        if (!goods.getShopId().equals(shop.getId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "仅可编辑自己店铺的商品");
        }
        if (categoryMapper.selectById(dto.getCategoryId()) == null) {
            throw new BusinessException(ResultCode.CATEGORY_NOT_FOUND);
        }

        String newName = dto.getName().trim();
        String newMainImage = StringUtils.hasText(dto.getMainImage()) ? dto.getMainImage() : goods.getMainImage();
        String newGallery = GoodsConverter.serializeGallery(dto.getGalleryImages(), newMainImage);
        String newDetailHtml = StringUtils.hasText(dto.getDetailHtml())
                ? HtmlSanitizer.sanitize(dto.getDetailHtml())
                : HtmlSanitizer.sanitize(goods.getDetailHtml());

        boolean keyFieldChanged = !Objects.equals(goods.getCategoryId(), dto.getCategoryId())
                || !Objects.equals(goods.getBrandId(), dto.getBrandId())
                || !Objects.equals(goods.getName(), newName)
                || !Objects.equals(goods.getSubtitle(), dto.getSubtitle())
                || !Objects.equals(goods.getMainImage(), newMainImage)
                || !Objects.equals(goods.getGalleryImages(), newGallery)
                || !Objects.equals(goods.getDetailHtml(), newDetailHtml)
                || compareDecimal(goods.getPrice(), dto.getPrice()) != 0;

        goods.setCategoryId(dto.getCategoryId());
        goods.setBrandId(dto.getBrandId());
        goods.setName(newName);
        goods.setSubtitle(dto.getSubtitle());
        goods.setMainImage(newMainImage);
        goods.setGalleryImages(newGallery);
        goods.setDetailHtml(newDetailHtml);
        goods.setPrice(dto.getPrice());
        goods.setOriginalPrice(dto.getOriginalPrice() != null ? dto.getOriginalPrice() : dto.getPrice());
        if (dto.getMarketEnable() != null) {
            goods.setMarketEnable(dto.getMarketEnable());
        }
        if (dto.getIsHot() != null) {
            goods.setIsHot(dto.getIsHot());
        }
        if (dto.getIsNew() != null) {
            goods.setIsNew(dto.getIsNew());
        }
        syncPriceAndStock(goods, dto);

        boolean skuKeyChanged = false;
        if (dto.getSkus() != null && !dto.getSkus().isEmpty()) {
            skuKeyChanged = upsertSkus(goods, dto.getSkus());
        }

        // 非自营店铺修改关键展示/价格字段，或驳回后重新提交，重置为待审核
        boolean isSelfOperated = shop.getSelfOperated() != null && shop.getSelfOperated() == 1;
        if (!isSelfOperated && (keyFieldChanged || skuKeyChanged || "REJECTED".equalsIgnoreCase(goods.getAuditStatus()))) {
            goods.setAuditStatus("PENDING");
            goods.setAuditRemark(null);
        }
        goods.setUpdateTime(LocalDateTime.now());
        goodsMapper.updateById(goods);
    }

    @Override
    public GoodsVO getById(Long id, AuthUser currentUser) {
        Goods goods = goodsMapper.selectById(id);
        if (goods == null) {
            throw new BusinessException(ResultCode.GOODS_NOT_FOUND);
        }
        Shop shop = shopMapper.selectById(goods.getShopId());
        boolean canPreview = canPreviewGoods(currentUser, shop);
        if (!canPreview) {
            if (goods.getMarketEnable() == null || goods.getMarketEnable() != 1
                    || !"APPROVED".equalsIgnoreCase(goods.getAuditStatus())) {
                throw new BusinessException(ResultCode.GOODS_OFF_SHELF);
            }
            if (shop == null || shop.getStatus() == null || shop.getStatus() != 1
                    || !"APPROVED".equalsIgnoreCase(shop.getAuditStatus())) {
                throw new BusinessException(ResultCode.SHOP_NOT_APPROVED);
            }
        }

        GoodsVO vo = GoodsConverter.toVO(goods);
        if (shop != null) {
            vo.setShopName(shop.getShopName());
            ShopVO shopVO = ShopConverter.toVO(shop);
            if (!canPreview) {
                shopVO.setOwnerUserId(null);
                shopVO.setOwnerUsername(null);
                shopVO.setAuditRemark(null);
            }
            vo.setShop(shopVO);
        }
        Category cat = categoryMapper.selectById(goods.getCategoryId());
        if (cat != null) {
            vo.setCategoryName(cat.getName());
        }
        if (goods.getBrandId() != null) {
            Brand brand = brandMapper.selectById(goods.getBrandId());
            if (brand != null) {
                vo.setBrandName(brand.getName());
            }
        }
        vo.setSkus(goodsSkuMapper.selectList(
                        new LambdaQueryWrapper<GoodsSku>()
                                .eq(GoodsSku::getGoodsId, id)
                                .orderByAsc(GoodsSku::getPrice))
                .stream()
                .map(GoodsConverter::toSkuVO)
                .collect(Collectors.toList()));
        if (currentUser != null && currentUser.getId() != null) {
            Long fav = userFavoriteMapper.selectCount(
                    new LambdaQueryWrapper<UserFavorite>()
                            .eq(UserFavorite::getUserId, currentUser.getId())
                            .eq(UserFavorite::getGoodsId, id));
            vo.setFavorited(fav != null && fav > 0);
        } else {
            vo.setFavorited(false);
        }
        return vo;
    }

    @Override
    public PageResult<GoodsVO> pagePublic(GoodsQueryDTO query) {
        query.setMarketEnable(1);
        query.setAuditStatus("APPROVED");
        List<Long> activeShopIds = shopMapper.selectList(
                        new LambdaQueryWrapper<Shop>()
                                .eq(Shop::getStatus, 1)
                                .eq(Shop::getAuditStatus, "APPROVED"))
                .stream()
                .map(Shop::getId)
                .collect(Collectors.toList());
        int pn = query.getPageNum() != null && query.getPageNum() > 0 ? query.getPageNum() : 1;
        int ps = query.getPageSize() != null && query.getPageSize() > 0 ? Math.min(query.getPageSize(), 100) : 12;
        if (activeShopIds.isEmpty() || (query.getShopId() != null && !activeShopIds.contains(query.getShopId()))) {
            return new PageResult<>(new ArrayList<>(), 0L, (long) pn, (long) ps);
        }
        return queryPage(query, activeShopIds);
    }

    @Override
    public PageResult<GoodsVO> pageSeller(Long sellerUserId, GoodsQueryDTO query) {
        Shop shop = requireSellerShop(sellerUserId);
        query.setShopId(shop.getId());
        return queryPage(query, null);
    }

    @Override
    public PageResult<GoodsVO> pageAdmin(GoodsQueryDTO query) {
        return queryPage(query, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleMarket(Long operatorUserId, String role, Long goodsId, Integer marketEnable) {
        if (marketEnable == null || (marketEnable != 0 && marketEnable != 1)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "上下架状态参数非法");
        }
        Goods goods = requireEditableGoods(operatorUserId, role, goodsId);
        goods.setMarketEnable(marketEnable);
        goods.setUpdateTime(LocalDateTime.now());
        goodsMapper.updateById(goods);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long goodsId, AuditDTO dto) {
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null) {
            throw new BusinessException(ResultCode.GOODS_NOT_FOUND);
        }
        String target = dto.getAuditStatus().trim().toUpperCase();
        if (!"APPROVED".equals(target) && !"REJECTED".equals(target)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "审核状态仅支持 APPROVED 或 REJECTED");
        }
        goods.setAuditStatus(target);
        goods.setAuditRemark(dto.getAuditRemark());
        goods.setUpdateTime(LocalDateTime.now());
        goodsMapper.updateById(goods);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long operatorUserId, String role, Long goodsId) {
        requireEditableGoods(operatorUserId, role, goodsId);
        goodsMapper.deleteById(goodsId);
        goodsSkuMapper.delete(new LambdaQueryWrapper<GoodsSku>().eq(GoodsSku::getGoodsId, goodsId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean toggleFavorite(Long userId, Long goodsId) {
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null) {
            throw new BusinessException(ResultCode.GOODS_NOT_FOUND);
        }
        UserFavorite existed = userFavoriteMapper.selectOne(
                new LambdaQueryWrapper<UserFavorite>()
                        .eq(UserFavorite::getUserId, userId)
                        .eq(UserFavorite::getGoodsId, goodsId));
        if (existed != null) {
            userFavoriteMapper.deleteById(existed.getId());
            return false;
        }
        Shop shop = shopMapper.selectById(goods.getShopId());
        if (goods.getMarketEnable() == null || goods.getMarketEnable() != 1
                || !"APPROVED".equalsIgnoreCase(goods.getAuditStatus())) {
            throw new BusinessException(ResultCode.GOODS_OFF_SHELF);
        }
        if (shop == null || shop.getStatus() == null || shop.getStatus() != 1
                || !"APPROVED".equalsIgnoreCase(shop.getAuditStatus())) {
            throw new BusinessException(ResultCode.SHOP_NOT_APPROVED);
        }
        // 若历史曾取消收藏（逻辑删除），直接原子恢复，避免触发 (user_id, goods_id) 唯一键冲突
        if (userFavoriteMapper.restoreDeleted(userId, goodsId) > 0) {
            return true;
        }
        UserFavorite entity = new UserFavorite();
        entity.setUserId(userId);
        entity.setGoodsId(goodsId);
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());
        entity.setDeleted(0);
        try {
            userFavoriteMapper.insert(entity);
        } catch (DuplicateKeyException ignored) {
            userFavoriteMapper.restoreDeleted(userId, goodsId);
        }
        return true;
    }

    @Override
    public List<GoodsVO> listFavorites(Long userId) {
        List<UserFavorite> list = userFavoriteMapper.selectList(
                new LambdaQueryWrapper<UserFavorite>()
                        .eq(UserFavorite::getUserId, userId)
                        .orderByDesc(UserFavorite::getUpdateTime));
        if (list.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> ids = list.stream().map(UserFavorite::getGoodsId).collect(Collectors.toList());
        return attachMeta(goodsMapper.selectBatchIds(ids));
    }

    private PageResult<GoodsVO> queryPage(GoodsQueryDTO q, List<Long> activeShopIds) {
        LambdaQueryWrapper<Goods> w = new LambdaQueryWrapper<>();
        if (activeShopIds != null) {
            w.in(Goods::getShopId, activeShopIds);
        }
        if (StringUtils.hasText(q.getKeyword())) {
            String kw = q.getKeyword().trim();
            w.and(x -> x.like(Goods::getName, kw).or().like(Goods::getSubtitle, kw));
        }
        if (q.getCategoryId() != null) {
            List<Category> sub = categoryMapper.selectList(
                    new LambdaQueryWrapper<Category>().eq(Category::getParentId, q.getCategoryId()));
            List<Long> ids = new ArrayList<>();
            ids.add(q.getCategoryId());
            sub.forEach(c -> ids.add(c.getId()));
            w.in(Goods::getCategoryId, ids);
        }
        if (q.getBrandId() != null) w.eq(Goods::getBrandId, q.getBrandId());
        if (q.getShopId() != null) w.eq(Goods::getShopId, q.getShopId());
        if (q.getMinPrice() != null) w.ge(Goods::getPrice, q.getMinPrice());
        if (q.getMaxPrice() != null) w.le(Goods::getPrice, q.getMaxPrice());
        if (q.getMarketEnable() != null) w.eq(Goods::getMarketEnable, q.getMarketEnable());
        if (StringUtils.hasText(q.getAuditStatus())) w.eq(Goods::getAuditStatus, q.getAuditStatus().trim().toUpperCase());
        if (q.getIsHot() != null) w.eq(Goods::getIsHot, q.getIsHot());
        if (q.getIsNew() != null) w.eq(Goods::getIsNew, q.getIsNew());

        String sort = q.getSort() != null ? q.getSort() : "default";
        switch (sort) {
            case "sales_desc" -> w.orderByDesc(Goods::getSalesCount);
            case "price_asc" -> w.orderByAsc(Goods::getPrice);
            case "price_desc" -> w.orderByDesc(Goods::getPrice);
            case "newest" -> w.orderByDesc(Goods::getCreateTime);
            default -> w.orderByDesc(Goods::getIsHot).orderByDesc(Goods::getSalesCount).orderByDesc(Goods::getId);
        }
        int pn = q.getPageNum() != null && q.getPageNum() > 0 ? q.getPageNum() : 1;
        int ps = q.getPageSize() != null && q.getPageSize() > 0 ? Math.min(q.getPageSize(), 100) : 12;
        Page<Goods> page = goodsMapper.selectPage(new Page<>(pn, ps), w);
        return PageResult.of(page, attachMeta(page.getRecords()));
    }

    private boolean canPreviewGoods(AuthUser currentUser, Shop shop) {
        if (currentUser == null) {
            return false;
        }
        if ("ADMIN".equalsIgnoreCase(currentUser.getRole())) {
            return true;
        }
        return "SELLER".equalsIgnoreCase(currentUser.getRole())
                && shop != null
                && Objects.equals(currentUser.getId(), shop.getOwnerUserId());
    }

    private List<GoodsVO> attachMeta(List<Goods> list) {
        if (list == null || list.isEmpty()) return new ArrayList<>();
        Map<Long, String> shops = shopMapper.selectList(null).stream()
                .collect(Collectors.toMap(Shop::getId, Shop::getShopName, (a, b) -> a));
        Map<Long, String> cats = categoryMapper.selectList(null).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName, (a, b) -> a));
        Map<Long, String> brands = brandMapper.selectList(null).stream()
                .collect(Collectors.toMap(Brand::getId, Brand::getName, (a, b) -> a));
        List<Long> ids = list.stream().map(Goods::getId).collect(Collectors.toList());
        Map<Long, List<GoodsSkuVO>> skuMap = goodsSkuMapper.selectList(
                        new LambdaQueryWrapper<GoodsSku>().in(GoodsSku::getGoodsId, ids))
                .stream()
                .collect(Collectors.groupingBy(GoodsSku::getGoodsId,
                        Collectors.mapping(GoodsConverter::toSkuVO, Collectors.toList())));

        return list.stream().map(g -> {
            GoodsVO vo = GoodsConverter.toVO(g);
            vo.setShopName(shops.getOrDefault(g.getShopId(), "-"));
            vo.setCategoryName(cats.getOrDefault(g.getCategoryId(), "-"));
            vo.setBrandName(g.getBrandId() != null ? brands.getOrDefault(g.getBrandId(), "-") : "-");
            vo.setSkus(skuMap.getOrDefault(g.getId(), new ArrayList<>()));
            return vo;
        }).collect(Collectors.toList());
    }

    private Goods requireEditableGoods(Long operatorUserId, String role, Long goodsId) {
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null) throw new BusinessException(ResultCode.GOODS_NOT_FOUND);
        if (!"ADMIN".equalsIgnoreCase(role)) {
            Shop shop = requireSellerShop(operatorUserId);
            if (!goods.getShopId().equals(shop.getId())) throw new BusinessException(ResultCode.FORBIDDEN);
        }
        return goods;
    }

    private Shop requireSellerShop(Long sellerUserId) {
        Shop shop = shopMapper.selectOne(new LambdaQueryWrapper<Shop>().eq(Shop::getOwnerUserId, sellerUserId));
        if (shop == null) throw new BusinessException(ResultCode.SHOP_NOT_FOUND, "请先完成店铺入驻");
        return shop;
    }

    private void syncPriceAndStock(Goods goods, GoodsSaveDTO dto) {
        if (dto.getSkus() != null && !dto.getSkus().isEmpty()) {
            BigDecimal minPrice = dto.getSkus().stream().map(GoodsSaveDTO.SkuSaveDTO::getPrice)
                    .min(Comparator.naturalOrder()).orElse(dto.getPrice());
            int totalStock = dto.getSkus().stream().mapToInt(s -> s.getStock() != null ? s.getStock() : 0).sum();
            goods.setPrice(minPrice);
            goods.setStock(totalStock);
        }
    }

    /**
     * SKU 增量更新：优先按 id 匹配，未传 id 时回退按 skuCode 或 specText 匹配，
     * 保留原 SKU 主键以避免破坏买家购物车、秒杀等关联引用；仅逻辑删除被移除的 SKU。
     */
    private boolean upsertSkus(Goods goods, List<GoodsSaveDTO.SkuSaveDTO> incomingSkus) {
        LocalDateTime now = LocalDateTime.now();
        List<GoodsSku> existingList = goodsSkuMapper.selectList(
                new LambdaQueryWrapper<GoodsSku>().eq(GoodsSku::getGoodsId, goods.getId()));
        Map<Long, GoodsSku> existingById = existingList.stream()
                .collect(Collectors.toMap(GoodsSku::getId, s -> s));

        Set<Long> retainedIds = new HashSet<>();
        boolean keyChanged = false;

        for (GoodsSaveDTO.SkuSaveDTO item : incomingSkus) {
            GoodsSku target = null;
            if (item.getId() != null) {
                target = existingById.get(item.getId());
            }
            if (target == null && StringUtils.hasText(item.getSkuCode())) {
                String code = item.getSkuCode().trim();
                target = existingList.stream()
                        .filter(s -> !retainedIds.contains(s.getId()) && code.equals(s.getSkuCode()))
                        .findFirst()
                        .orElse(null);
            }
            if (target == null && StringUtils.hasText(item.getSpecText())) {
                String spec = item.getSpecText().trim();
                target = existingList.stream()
                        .filter(s -> !retainedIds.contains(s.getId()) && spec.equals(s.getSpecText()))
                        .findFirst()
                        .orElse(null);
            }

            if (target != null) {
                String nextSpec = item.getSpecText().trim();
                String nextImage = StringUtils.hasText(item.getImage()) ? item.getImage() : target.getImage();
                if (!StringUtils.hasText(nextImage)) {
                    nextImage = goods.getMainImage();
                }
                if (!Objects.equals(target.getSpecText(), nextSpec)
                        || compareDecimal(target.getPrice(), item.getPrice()) != 0
                        || !Objects.equals(target.getImage(), nextImage)) {
                    keyChanged = true;
                }
                if (StringUtils.hasText(item.getSkuCode())) {
                    target.setSkuCode(item.getSkuCode().trim());
                }
                target.setSpecText(nextSpec);
                if (item.getSpecJson() != null) {
                    target.setSpecJson(item.getSpecJson());
                }
                target.setImage(nextImage);
                target.setPrice(item.getPrice());
                target.setOriginalPrice(item.getOriginalPrice() != null ? item.getOriginalPrice() : item.getPrice());
                target.setStock(item.getStock());
                target.setUpdateTime(now);
                goodsSkuMapper.updateById(target);
                retainedIds.add(target.getId());
            } else {
                keyChanged = true;
                GoodsSku created = GoodsConverter.toSkuEntity(item, goods.getId(), goods.getMainImage());
                created.setCreateTime(now);
                created.setUpdateTime(now);
                goodsSkuMapper.insert(created);
                retainedIds.add(created.getId());
            }
        }

        for (GoodsSku oldSku : existingList) {
            if (!retainedIds.contains(oldSku.getId())) {
                keyChanged = true;
                goodsSkuMapper.deleteById(oldSku.getId());
            }
        }
        return keyChanged;
    }

    private int compareDecimal(BigDecimal a, BigDecimal b) {
        if (a == null && b == null) return 0;
        if (a == null) return -1;
        if (b == null) return 1;
        return a.compareTo(b);
    }

    private void persistSkus(Goods goods, List<GoodsSaveDTO.SkuSaveDTO> skus) {
        LocalDateTime now = LocalDateTime.now();
        if (skus == null || skus.isEmpty()) {
            GoodsSku sku = new GoodsSku();
            sku.setGoodsId(goods.getId());
            sku.setSkuCode("SKU-" + goods.getId() + "-DEF");
            sku.setSpecText("默认标准版");
            sku.setSpecJson("{\"版本\":\"标准版\"}");
            sku.setImage(goods.getMainImage());
            sku.setPrice(goods.getPrice());
            sku.setOriginalPrice(goods.getOriginalPrice());
            sku.setStock(goods.getStock() != null && goods.getStock() > 0 ? goods.getStock() : 50);
            sku.setCreateTime(now);
            sku.setUpdateTime(now);
            sku.setDeleted(0);
            goodsSkuMapper.insert(sku);
            return;
        }
        for (GoodsSaveDTO.SkuSaveDTO item : skus) {
            GoodsSku sku = GoodsConverter.toSkuEntity(item, goods.getId(), goods.getMainImage());
            sku.setCreateTime(now);
            sku.setUpdateTime(now);
            goodsSkuMapper.insert(sku);
        }
    }
}
