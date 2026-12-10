package com.minishop.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.minishop.common.exception.BusinessException;
import com.minishop.common.result.ResultCode;
import com.minishop.converter.ServiceFeedbackConverter;
import com.minishop.dto.AfterSaleApplyDTO;
import com.minishop.dto.AuditDTO;
import com.minishop.entity.*;
import com.minishop.mapper.*;
import com.minishop.service.AfterSaleService;
import com.minishop.vo.AfterSaleVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AfterSaleServiceImpl implements AfterSaleService {

    private static final Set<String> APPLICABLE_ORDER_STATUS = Set.of("WAIT_SHIP", "WAIT_RECEIVE", "COMPLETED");
    private static final Set<String> VALID_SERVICE_TYPES = Set.of("REFUND_ONLY", "RETURN_REFUND");

    private final AfterSaleMapper afterSaleMapper;
    private final TradeOrderMapper tradeOrderMapper;
    private final OrderItemMapper orderItemMapper;
    private final GoodsSkuMapper goodsSkuMapper;
    private final GoodsMapper goodsMapper;
    private final SeckillGoodsMapper seckillGoodsMapper;
    private final UserCouponMapper userCouponMapper;
    private final ShopMapper shopMapper;
    private final UserMapper userMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long apply(Long userId, AfterSaleApplyDTO dto) {
        // 1. 业务校验：订单归属、无进行中售后单、状态与售后类型合法
        TradeOrder order = tradeOrderMapper.selectById(dto.getOrderId());
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.ORDER_NOT_FOUND);
        }
        Long pending = afterSaleMapper.selectCount(
                new LambdaQueryWrapper<AfterSale>()
                        .eq(AfterSale::getOrderId, order.getId())
                        .eq(AfterSale::getStatus, "PENDING"));
        if (pending != null && pending > 0) {
            throw new BusinessException(ResultCode.AFTER_SALE_EXISTS);
        }
        String originStatus = order.getOrderStatus() != null ? order.getOrderStatus().trim().toUpperCase() : "";
        if (!APPLICABLE_ORDER_STATUS.contains(originStatus)) {
            throw new BusinessException(ResultCode.ORDER_STATUS_INVALID, "当前订单状态不能申请售后");
        }
        String serviceType = dto.getServiceType().trim().toUpperCase();
        if (!VALID_SERVICE_TYPES.contains(serviceType)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "不支持的售后类型");
        }

        // 2. 构建实体并记录原订单状态后持久化
        LocalDateTime now = LocalDateTime.now();
        AfterSale entity = new AfterSale();
        entity.setServiceSn("AS" + now.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + ThreadLocalRandom.current().nextInt(100, 999));
        entity.setOrderId(order.getId());
        entity.setOrderSn(order.getOrderSn());
        entity.setUserId(userId);
        entity.setShopId(order.getShopId());
        entity.setServiceType(serviceType);
        entity.setRefundAmount(order.getPayAmount());
        entity.setReason(dto.getReason().trim());
        entity.setDescription(dto.getDescription());
        entity.setStatus("PENDING");
        entity.setOriginOrderStatus(originStatus);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        entity.setDeleted(0);
        afterSaleMapper.insert(entity);

        // 3. 订单标记售后中
        order.setOrderStatus("AFTER_SALE");
        order.setUpdateTime(now);
        tradeOrderMapper.updateById(order);

        // 4. 返回主键
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handle(Long operatorUserId, String role, Long id, AuditDTO dto) {
        AfterSale entity = afterSaleMapper.selectById(id);
        if (entity == null) throw new BusinessException(ResultCode.AFTER_SALE_NOT_FOUND);
        if (!"PENDING".equalsIgnoreCase(entity.getStatus())) {
            throw new BusinessException(ResultCode.ORDER_STATUS_INVALID, "该售后单已处理");
        }
        if (!"ADMIN".equalsIgnoreCase(role)) {
            Shop shop = shopMapper.selectOne(new LambdaQueryWrapper<Shop>().eq(Shop::getOwnerUserId, operatorUserId));
            if (shop == null || !entity.getShopId().equals(shop.getId())) {
                throw new BusinessException(ResultCode.FORBIDDEN);
            }
        }

        String decision = dto.getAuditStatus().trim().toUpperCase();
        if (!"APPROVED".equals(decision) && !"REJECTED".equals(decision)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "审核状态仅支持 APPROVED 或 REJECTED");
        }

        LocalDateTime now = LocalDateTime.now();
        String targetAfterSaleStatus = "APPROVED".equals(decision) ? "COMPLETED" : "REJECTED";

        // 原子更新售后单状态，防止并发重复退款
        int updated = afterSaleMapper.update(null, new LambdaUpdateWrapper<AfterSale>()
                .eq(AfterSale::getId, id)
                .eq(AfterSale::getStatus, "PENDING")
                .set(AfterSale::getStatus, targetAfterSaleStatus)
                .set(AfterSale::getSellerRemark, dto.getAuditRemark())
                .set(AfterSale::getHandleTime, now)
                .set(AfterSale::getUpdateTime, now));
        if (updated == 0) {
            throw new BusinessException(ResultCode.ORDER_STATUS_INVALID, "该售后单已处理");
        }

        TradeOrder order = tradeOrderMapper.selectById(entity.getOrderId());
        if ("APPROVED".equals(decision)) {
            // 1. 按原支付渠道退款并同步扣回该单赠送积分：仅余额支付订单退回站内余额，第三方支付不向站内余额入账以防资金虚增
            BigDecimal refundAmount = entity.getRefundAmount() != null ? entity.getRefundAmount() : BigDecimal.ZERO;
            int rewardPoints = order != null && order.getPayAmount() != null
                    ? order.getPayAmount().divideToIntegralValue(BigDecimal.TEN).intValue()
                    : 0;
            boolean paidByBalance = order != null && "BALANCE".equalsIgnoreCase(order.getPayMethod());
            if (paidByBalance) {
                userMapper.refundBalanceAndDeductPoints(entity.getUserId(), refundAmount, rewardPoints);
            } else if (rewardPoints > 0) {
                userMapper.deductPoints(entity.getUserId(), rewardPoints);
            }

            if (order != null) {
                // 2. 更新订单状态并记录取消时间
                order.setOrderStatus("CANCELLED");
                order.setCancelTime(now);
                order.setUpdateTime(now);
                tradeOrderMapper.updateById(order);

                // 3. 原子回滚 SKU 库存、SPU 库存/销量及秒杀销量
                List<OrderItem> items = orderItemMapper.selectList(
                        new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order.getId()));
                for (OrderItem oi : items) {
                    goodsSkuMapper.restoreStock(oi.getSkuId(), oi.getQuantity());
                    goodsMapper.restoreStockAndSubSales(oi.getGoodsId(), oi.getQuantity());
                    if (oi.getSeckillGoodsId() != null) {
                        seckillGoodsMapper.decrementSoldCount(oi.getSeckillGoodsId(), oi.getQuantity());
                    }
                }

                // 4. 原子返还优惠券
                if (order.getUserCouponId() != null) {
                    userCouponMapper.restoreCoupon(order.getUserCouponId());
                }
            }
        } else {
            if (order != null) {
                order.setOrderStatus(resolveRestoreOrderStatus(entity, order));
                order.setUpdateTime(now);
                tradeOrderMapper.updateById(order);
            }
        }
    }

    private String resolveRestoreOrderStatus(AfterSale entity, TradeOrder order) {
        if (StringUtils.hasText(entity.getOriginOrderStatus())
                && APPLICABLE_ORDER_STATUS.contains(entity.getOriginOrderStatus().trim().toUpperCase())) {
            return entity.getOriginOrderStatus().trim().toUpperCase();
        }
        if (order.getReceiveTime() != null) {
            return "COMPLETED";
        }
        if (order.getShipTime() != null) {
            return "WAIT_RECEIVE";
        }
        return "WAIT_SHIP";
    }

    @Override
    public List<AfterSaleVO> listBuyer(Long userId) {
        return enrich(afterSaleMapper.selectList(
                new LambdaQueryWrapper<AfterSale>()
                        .eq(AfterSale::getUserId, userId)
                        .orderByDesc(AfterSale::getCreateTime)));
    }

    @Override
    public List<AfterSaleVO> listSeller(Long sellerUserId) {
        Shop shop = shopMapper.selectOne(new LambdaQueryWrapper<Shop>().eq(Shop::getOwnerUserId, sellerUserId));
        if (shop == null) throw new BusinessException(ResultCode.SHOP_NOT_FOUND);
        return enrich(afterSaleMapper.selectList(
                new LambdaQueryWrapper<AfterSale>()
                        .eq(AfterSale::getShopId, shop.getId())
                        .orderByDesc(AfterSale::getCreateTime)));
    }

    @Override
    public List<AfterSaleVO> listAdmin(String status) {
        LambdaQueryWrapper<AfterSale> w = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) {
            w.eq(AfterSale::getStatus, status.trim().toUpperCase());
        }
        w.orderByDesc(AfterSale::getCreateTime);
        return enrich(afterSaleMapper.selectList(w));
    }

    private List<AfterSaleVO> enrich(List<AfterSale> list) {
        Map<Long, String> userMap = userMapper.selectList(null).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername, (a, b) -> a));
        Map<Long, String> shopMap = shopMapper.selectList(null).stream()
                .collect(Collectors.toMap(Shop::getId, Shop::getShopName, (a, b) -> a));
        return list.stream().map(e -> {
            AfterSaleVO vo = ServiceFeedbackConverter.toAfterSaleVO(e);
            vo.setBuyerUsername(userMap.getOrDefault(e.getUserId(), "-"));
            vo.setShopName(shopMap.getOrDefault(e.getShopId(), "-"));
            return vo;
        }).collect(Collectors.toList());
    }
}
