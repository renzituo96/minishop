package com.minishop.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.minishop.common.exception.BusinessException;
import com.minishop.common.result.ResultCode;
import com.minishop.common.security.AuthUser;
import com.minishop.converter.ShopConverter;
import com.minishop.dto.AuditDTO;
import com.minishop.dto.ShopCreateDTO;
import com.minishop.entity.Goods;
import com.minishop.entity.Shop;
import com.minishop.entity.User;
import com.minishop.mapper.GoodsMapper;
import com.minishop.mapper.ShopMapper;
import com.minishop.mapper.UserMapper;
import com.minishop.service.ShopService;
import com.minishop.vo.ShopVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ShopServiceImpl implements ShopService {

    private final ShopMapper shopMapper;
    private final UserMapper userMapper;
    private final GoodsMapper goodsMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long apply(Long ownerUserId, ShopCreateDTO dto) {
        // 1. 业务校验：一个账号仅可申请一家店铺，且店铺名唯一
        Long existOwner = shopMapper.selectCount(
                new LambdaQueryWrapper<Shop>().eq(Shop::getOwnerUserId, ownerUserId));
        if (existOwner != null && existOwner > 0) {
            throw new BusinessException(ResultCode.SHOP_ALREADY_EXISTS);
        }
        Long existName = shopMapper.selectCount(
                new LambdaQueryWrapper<Shop>().eq(Shop::getShopName, dto.getShopName().trim()));
        if (existName != null && existName > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "店铺名称已被使用");
        }

        // 2. DTO -> Entity
        Shop shop = ShopConverter.toEntity(dto, ownerUserId);
        shop.setCreateTime(LocalDateTime.now());
        shop.setUpdateTime(LocalDateTime.now());

        // 3. 持久化
        shopMapper.insert(shop);

        // 4. 返回主键
        return shop.getId();
    }

    @Override
    public ShopVO getById(Long id, AuthUser currentUser) {
        Shop shop = shopMapper.selectById(id);
        if (shop == null) {
            throw new BusinessException(ResultCode.SHOP_NOT_FOUND);
        }
        boolean privileged = isPrivileged(currentUser, shop);
        if (!privileged) {
            if (shop.getStatus() == null || shop.getStatus() != 1
                    || !"APPROVED".equalsIgnoreCase(shop.getAuditStatus())) {
                throw new BusinessException(ResultCode.SHOP_NOT_APPROVED);
            }
        }
        return buildShopVO(shop, privileged);
    }

    @Override
    public ShopVO getByOwnerUserId(Long ownerUserId) {
        Shop shop = shopMapper.selectOne(
                new LambdaQueryWrapper<Shop>().eq(Shop::getOwnerUserId, ownerUserId));
        if (shop == null) {
            throw new BusinessException(ResultCode.SHOP_NOT_FOUND);
        }
        return buildShopVO(shop, true);
    }

    @Override
    public List<ShopVO> listPublic(String keyword) {
        LambdaQueryWrapper<Shop> wrapper = new LambdaQueryWrapper<Shop>()
                .eq(Shop::getAuditStatus, "APPROVED")
                .eq(Shop::getStatus, 1);
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Shop::getShopName, keyword.trim());
        }
        wrapper.orderByDesc(Shop::getCreateTime);

        return shopMapper.selectList(wrapper).stream()
                .map(shop -> {
                    ShopVO vo = ShopConverter.toVO(shop);
                    vo.setOwnerUserId(null);
                    vo.setOwnerUsername(null);
                    vo.setAuditRemark(null);
                    vo.setGoodsCount(goodsMapper.selectCount(
                            new LambdaQueryWrapper<Goods>()
                                    .eq(Goods::getShopId, shop.getId())
                                    .eq(Goods::getMarketEnable, 1)
                                    .eq(Goods::getAuditStatus, "APPROVED")));
                    return vo;
                })
                .collect(Collectors.toList());
    }

    @Override
    public List<ShopVO> listAdmin(String keyword, String auditStatus) {
        LambdaQueryWrapper<Shop> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Shop::getShopName, keyword.trim());
        }
        if (StringUtils.hasText(auditStatus)) {
            wrapper.eq(Shop::getAuditStatus, auditStatus.trim().toUpperCase());
        }
        wrapper.orderByDesc(Shop::getCreateTime);

        List<Shop> shops = shopMapper.selectList(wrapper);
        Map<Long, String> userMap = userMapper.selectList(null).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername, (a, b) -> a));

        return shops.stream().map(shop -> {
            ShopVO vo = ShopConverter.toVO(shop);
            vo.setOwnerUsername(userMap.getOrDefault(shop.getOwnerUserId(), "-"));
            vo.setGoodsCount(goodsMapper.selectCount(
                    new LambdaQueryWrapper<Goods>().eq(Goods::getShopId, shop.getId())));
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ShopVO updateMyShop(Long ownerUserId, ShopCreateDTO dto) {
        // 1. 业务校验
        Shop shop = shopMapper.selectOne(
                new LambdaQueryWrapper<Shop>().eq(Shop::getOwnerUserId, ownerUserId));
        if (shop == null) {
            throw new BusinessException(ResultCode.SHOP_NOT_FOUND);
        }
        String newName = dto.getShopName().trim();
        Long dupName = shopMapper.selectCount(
                new LambdaQueryWrapper<Shop>()
                        .eq(Shop::getShopName, newName)
                        .ne(Shop::getId, shop.getId()));
        if (dupName != null && dupName > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "店铺名称已被使用");
        }

        // 2. 更新字段
        shop.setShopName(newName);
        if (StringUtils.hasText(dto.getLogo())) {
            shop.setLogo(dto.getLogo());
        }
        shop.setDescription(dto.getDescription());
        shop.setContactPhone(dto.getContactPhone());
        shop.setProvince(dto.getProvince());
        shop.setCity(dto.getCity());
        shop.setAddress(dto.getAddress());
        shop.setUpdateTime(LocalDateTime.now());

        // 3. 持久化
        shopMapper.updateById(shop);

        // 4. Entity -> VO
        return ShopConverter.toVO(shop);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id, AuditDTO dto) {
        // 1. 校验店铺存在
        Shop shop = shopMapper.selectById(id);
        if (shop == null) {
            throw new BusinessException(ResultCode.SHOP_NOT_FOUND);
        }

        // 2. 更新审核状态；若审核通过则同步升级店主角色为 SELLER
        String targetStatus = dto.getAuditStatus().trim().toUpperCase();
        if (!"APPROVED".equals(targetStatus) && !"REJECTED".equals(targetStatus)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "审核状态仅支持 APPROVED 或 REJECTED");
        }
        shop.setAuditStatus(targetStatus);
        shop.setAuditRemark(dto.getAuditRemark());
        shop.setUpdateTime(LocalDateTime.now());
        shopMapper.updateById(shop);

        if ("APPROVED".equals(targetStatus)) {
            User owner = userMapper.selectById(shop.getOwnerUserId());
            if (owner != null && "BUYER".equalsIgnoreCase(owner.getRole())) {
                owner.setRole("SELLER");
                owner.setUpdateTime(LocalDateTime.now());
                userMapper.updateById(owner);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "店铺状态参数非法");
        }
        Shop shop = shopMapper.selectById(id);
        if (shop == null) {
            throw new BusinessException(ResultCode.SHOP_NOT_FOUND);
        }
        shop.setStatus(status);
        shop.setUpdateTime(LocalDateTime.now());
        shopMapper.updateById(shop);
    }

    private boolean isPrivileged(AuthUser currentUser, Shop shop) {
        if (currentUser == null) {
            return false;
        }
        if ("ADMIN".equalsIgnoreCase(currentUser.getRole())) {
            return true;
        }
        return Objects.equals(currentUser.getId(), shop.getOwnerUserId());
    }

    private ShopVO buildShopVO(Shop shop, boolean privileged) {
        ShopVO vo = ShopConverter.toVO(shop);
        vo.setGoodsCount(goodsMapper.selectCount(
                new LambdaQueryWrapper<Goods>()
                        .eq(Goods::getShopId, shop.getId())
                        .eq(Goods::getMarketEnable, 1)
                        .eq(Goods::getAuditStatus, "APPROVED")));
        if (privileged) {
            User owner = userMapper.selectById(shop.getOwnerUserId());
            if (owner != null) {
                vo.setOwnerUsername(owner.getUsername());
            }
        } else {
            vo.setOwnerUserId(null);
            vo.setOwnerUsername(null);
            vo.setAuditRemark(null);
        }
        return vo;
    }
}
