package com.minishop.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.minishop.common.exception.BusinessException;
import com.minishop.common.result.PageResult;
import com.minishop.common.result.ResultCode;
import com.minishop.converter.OrderConverter;
import com.minishop.dto.OrderCreateDTO;
import com.minishop.dto.OrderShipDTO;
import com.minishop.entity.*;
import com.minishop.mapper.*;
import com.minishop.service.OrderService;
import com.minishop.vo.OrderVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private static final Set<String> ALLOWED_PAY_METHODS = Set.of("BALANCE", "WECHAT", "ALIPAY");

    private final TradeOrderMapper tradeOrderMapper;
    private final OrderItemMapper orderItemMapper;
    private final CartItemMapper cartItemMapper;
    private final UserAddressMapper addressMapper;
    private final GoodsMapper goodsMapper;
    private final GoodsSkuMapper goodsSkuMapper;
    private final ShopMapper shopMapper;
    private final UserMapper userMapper;
    private final UserCouponMapper userCouponMapper;
    private final SeckillGoodsMapper seckillGoodsMapper;
    private final SeckillActivityMapper seckillActivityMapper;

    @Value("${minishop.payment.mock-third-party-enabled:true}")
    private boolean mockThirdPartyPayEnabled;

    private record LineItem(Shop shop, Goods goods, GoodsSku sku, int quantity, BigDecimal unitPrice, SeckillGoods seckillGoods) {}

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<OrderVO> create(Long userId, OrderCreateDTO dto) {
        // 1. 业务校验：收货地址归属当前用户
        UserAddress address = addressMapper.selectById(dto.getAddressId());
        if (address == null || !address.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.ADDRESS_NOT_FOUND);
        }

        // 2. 组装待结算商品行（支持直接购买或购物车结算）
        List<LineItem> lines = new ArrayList<>();
        boolean fromCart = (dto.getDirectSkuId() == null);
        if (fromCart) {
            List<CartItem> checked = cartItemMapper.selectList(
                    new LambdaQueryWrapper<CartItem>()
                            .eq(CartItem::getUserId, userId)
                            .eq(CartItem::getChecked, 1));
            if (checked.isEmpty()) {
                throw new BusinessException(ResultCode.CART_EMPTY);
            }
            for (CartItem ci : checked) {
                lines.add(buildLine(ci.getSkuId(), ci.getQuantity(), null));
            }
        } else {
            if (dto.getDirectQuantity() != null && dto.getDirectQuantity() <= 0) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "购买数量必须大于0");
            }
            int qty = dto.getDirectQuantity() != null ? dto.getDirectQuantity() : 1;
            lines.add(buildLine(dto.getDirectSkuId(), qty, dto.getSeckillGoodsId()));
        }

        // 3. 校验可选优惠券
        UserCoupon coupon = null;
        if (dto.getUserCouponId() != null) {
            coupon = userCouponMapper.selectById(dto.getUserCouponId());
            if (coupon == null || !coupon.getUserId().equals(userId)
                    || !"UNUSED".equalsIgnoreCase(coupon.getStatus())
                    || coupon.getEndTime().isBefore(LocalDateTime.now())) {
                throw new BusinessException(ResultCode.COUPON_UNAVAILABLE);
            }
        }

        // 4. 按店铺拆单（按 shopId/skuId 确定性排序，避免并发锁顺序不一致导致死锁）
        Map<Long, List<LineItem>> byShop = lines.stream()
                .collect(Collectors.groupingBy(l -> l.goods().getShopId(), TreeMap::new, Collectors.toList()));
        LocalDateTime now = LocalDateTime.now();
        String fullAddress = address.getProvince() + address.getCity() + address.getDistrict() + address.getDetailAddress();
        boolean couponApplied = false;
        List<OrderVO> createdOrders = new ArrayList<>();

        for (Map.Entry<Long, List<LineItem>> entry : byShop.entrySet()) {
            Long shopId = entry.getKey();
            List<LineItem> shopLines = entry.getValue().stream()
                    .sorted(Comparator.comparing(l -> l.sku().getId()))
                    .collect(Collectors.toList());
            Shop shop = shopLines.get(0).shop();
            String shopName = shop != null ? shop.getShopName() : "自营店铺";

            BigDecimal totalAmount = BigDecimal.ZERO;
            for (LineItem line : shopLines) {
                totalAmount = totalAmount.add(line.unitPrice().multiply(BigDecimal.valueOf(line.quantity())));
            }

            BigDecimal discount = BigDecimal.ZERO;
            Long appliedCouponId = null;
            if (coupon != null && !couponApplied
                    && (coupon.getShopId() == 0L || coupon.getShopId().equals(shopId))
                    && totalAmount.compareTo(coupon.getMinSpend()) >= 0) {
                discount = coupon.getDiscountAmount().min(totalAmount);
                appliedCouponId = coupon.getId();
                couponApplied = true;
            }

            BigDecimal payAmount = totalAmount.subtract(discount).max(BigDecimal.ZERO);
            TradeOrder order = new TradeOrder();
            order.setOrderSn(generateOrderSn());
            order.setUserId(userId);
            order.setShopId(shopId);
            order.setShopName(shopName);
            order.setTotalAmount(totalAmount);
            order.setDiscountAmount(discount);
            order.setFreightAmount(BigDecimal.ZERO);
            order.setPayAmount(payAmount);
            order.setUserCouponId(appliedCouponId);
            order.setOrderStatus("WAIT_PAY");
            order.setReceiverName(address.getReceiverName());
            order.setReceiverPhone(address.getReceiverPhone());
            order.setReceiverAddress(fullAddress);
            order.setBuyerRemark(dto.getBuyerRemark());
            order.setCreateTime(now);
            order.setUpdateTime(now);
            order.setDeleted(0);
            tradeOrderMapper.insert(order);

            if (appliedCouponId != null) {
                int usedRows = userCouponMapper.markUsed(appliedCouponId, userId, order.getId());
                if (usedRows == 0) {
                    throw new BusinessException(ResultCode.COUPON_UNAVAILABLE);
                }
            }

            List<OrderVO.OrderItemVO> itemVos = new ArrayList<>();
            for (LineItem line : shopLines) {
                GoodsSku sku = line.sku();
                Goods goods = line.goods();

                // 原子条件扣减 SKU 库存，防止并发超卖
                int skuUpdated = goodsSkuMapper.deductStock(sku.getId(), line.quantity());
                if (skuUpdated == 0) {
                    throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH, goods.getName() + " 库存不足");
                }

                // 原子扣减 SPU 库存并累加销量
                goodsMapper.deductStockAndAddSales(goods.getId(), line.quantity());

                // 原子累加秒杀销量，防止秒杀超卖
                if (line.seckillGoods() != null) {
                    int sgUpdated = seckillGoodsMapper.incrementSoldCount(line.seckillGoods().getId(), line.quantity());
                    if (sgUpdated == 0) {
                        throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH, "秒杀库存已抢光");
                    }
                }

                OrderItem oi = new OrderItem();
                oi.setOrderId(order.getId());
                oi.setOrderSn(order.getOrderSn());
                oi.setGoodsId(goods.getId());
                oi.setSkuId(sku.getId());
                oi.setSeckillGoodsId(line.seckillGoods() != null ? line.seckillGoods().getId() : null);
                oi.setGoodsName(goods.getName());
                oi.setGoodsImage(sku.getImage() != null ? sku.getImage() : goods.getMainImage());
                oi.setSpecText(sku.getSpecText());
                oi.setUnitPrice(line.unitPrice());
                oi.setQuantity(line.quantity());
                oi.setSubtotalAmount(line.unitPrice().multiply(BigDecimal.valueOf(line.quantity())));
                oi.setCommented(0);
                oi.setCreateTime(now);
                oi.setUpdateTime(now);
                oi.setDeleted(0);
                orderItemMapper.insert(oi);
                itemVos.add(OrderConverter.toItemVO(oi));
            }

            OrderVO vo = OrderConverter.toVO(order);
            vo.setItems(itemVos);
            createdOrders.add(vo);
        }

        if (fromCart) {
            cartItemMapper.delete(new LambdaQueryWrapper<CartItem>()
                    .eq(CartItem::getUserId, userId)
                    .eq(CartItem::getChecked, 1));
        }

        return createdOrders;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void pay(Long userId, List<Long> orderIds, String payMethod) {
        if (orderIds == null || orderIds.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请选择需要支付的订单");
        }
        String method = StringUtils.hasText(payMethod) ? payMethod.trim().toUpperCase() : "BALANCE";
        if (!ALLOWED_PAY_METHODS.contains(method)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "不支持的支付方式");
        }
        if (!"BALANCE".equals(method) && !mockThirdPartyPayEnabled) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "当前环境暂未开通第三方模拟支付，请使用余额支付");
        }

        List<Long> distinctIds = orderIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
        if (distinctIds.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请选择需要支付的订单");
        }

        List<TradeOrder> orders = tradeOrderMapper.selectBatchIds(distinctIds);
        if (orders.size() != distinctIds.size()) {
            throw new BusinessException(ResultCode.ORDER_NOT_FOUND);
        }
        orders.sort(Comparator.comparing(TradeOrder::getId));

        BigDecimal totalPay = BigDecimal.ZERO;
        for (TradeOrder order : orders) {
            if (!order.getUserId().equals(userId)) {
                throw new BusinessException(ResultCode.FORBIDDEN);
            }
            if (!"WAIT_PAY".equalsIgnoreCase(order.getOrderStatus())) {
                throw new BusinessException(ResultCode.ORDER_STATUS_INVALID, "订单已支付或已取消");
            }
            totalPay = totalPay.add(order.getPayAmount());
        }

        // 先原子流转订单状态，防止并发重复支付
        for (TradeOrder order : orders) {
            int paidRows = tradeOrderMapper.markPaid(order.getId(), userId, method);
            if (paidRows == 0) {
                throw new BusinessException(ResultCode.ORDER_STATUS_INVALID, "订单已支付或已取消");
            }
        }

        // 支付成功扣减余额并赠送积分（每满10元送1积分）
        int rewardPoints = totalPay.divideToIntegralValue(BigDecimal.TEN).intValue();
        if ("BALANCE".equals(method)) {
            int deducted = userMapper.deductBalanceAndAddPoints(userId, totalPay, rewardPoints);
            if (deducted == 0) {
                User user = userMapper.selectById(userId);
                if (user == null) {
                    throw new BusinessException(ResultCode.USER_NOT_FOUND);
                }
                throw new BusinessException(ResultCode.BALANCE_NOT_ENOUGH);
            }
        } else {
            int updated = userMapper.addPoints(userId, rewardPoints);
            if (updated == 0) {
                throw new BusinessException(ResultCode.USER_NOT_FOUND);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void ship(Long sellerUserId, Long orderId, OrderShipDTO dto) {
        Shop shop = shopMapper.selectOne(new LambdaQueryWrapper<Shop>().eq(Shop::getOwnerUserId, sellerUserId));
        if (shop == null) throw new BusinessException(ResultCode.SHOP_NOT_FOUND);

        TradeOrder order = tradeOrderMapper.selectById(orderId);
        if (order == null) throw new BusinessException(ResultCode.ORDER_NOT_FOUND);
        if (!order.getShopId().equals(shop.getId())) throw new BusinessException(ResultCode.FORBIDDEN);
        if (!"WAIT_SHIP".equalsIgnoreCase(order.getOrderStatus())) {
            throw new BusinessException(ResultCode.ORDER_STATUS_INVALID, "当前订单非待发货状态");
        }

        order.setLogisticsCompany(dto.getLogisticsCompany().trim());
        order.setTrackingNo(dto.getTrackingNo().trim());
        order.setOrderStatus("WAIT_RECEIVE");
        order.setShipTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());
        tradeOrderMapper.updateById(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmReceive(Long userId, Long orderId) {
        TradeOrder order = tradeOrderMapper.selectById(orderId);
        if (order == null) throw new BusinessException(ResultCode.ORDER_NOT_FOUND);
        if (!order.getUserId().equals(userId)) throw new BusinessException(ResultCode.FORBIDDEN);
        if (!"WAIT_RECEIVE".equalsIgnoreCase(order.getOrderStatus())) {
            throw new BusinessException(ResultCode.ORDER_STATUS_INVALID, "当前订单非待收货状态");
        }
        order.setOrderStatus("COMPLETED");
        order.setReceiveTime(LocalDateTime.now());
        order.setUpdateTime(LocalDateTime.now());
        tradeOrderMapper.updateById(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long userId, String role, Long orderId) {
        TradeOrder order = tradeOrderMapper.selectById(orderId);
        if (order == null) throw new BusinessException(ResultCode.ORDER_NOT_FOUND);
        if (!"ADMIN".equalsIgnoreCase(role) && !order.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        if (!"WAIT_PAY".equalsIgnoreCase(order.getOrderStatus())) {
            throw new BusinessException(ResultCode.ORDER_STATUS_INVALID, "仅待付款订单可直接取消");
        }

        // 原子取消状态，避免并发重复回滚库存
        int cancelled = tradeOrderMapper.markCancelled(orderId);
        if (cancelled == 0) {
            throw new BusinessException(ResultCode.ORDER_STATUS_INVALID, "仅待付款订单可直接取消");
        }

        // 原子回滚库存、销量与秒杀销量
        List<OrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, orderId));
        for (OrderItem oi : items) {
            goodsSkuMapper.restoreStock(oi.getSkuId(), oi.getQuantity());
            goodsMapper.restoreStockAndSubSales(oi.getGoodsId(), oi.getQuantity());
            if (oi.getSeckillGoodsId() != null) {
                seckillGoodsMapper.decrementSoldCount(oi.getSeckillGoodsId(), oi.getQuantity());
            }
        }

        // 原子返还优惠券
        if (order.getUserCouponId() != null) {
            userCouponMapper.restoreCoupon(order.getUserCouponId());
        }
    }

    @Override
    public OrderVO getById(Long userId, String role, Long orderId) {
        TradeOrder order = tradeOrderMapper.selectById(orderId);
        if (order == null) throw new BusinessException(ResultCode.ORDER_NOT_FOUND);
        if ("BUYER".equalsIgnoreCase(role) && !order.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        if ("SELLER".equalsIgnoreCase(role)) {
            Shop shop = shopMapper.selectOne(new LambdaQueryWrapper<Shop>().eq(Shop::getOwnerUserId, userId));
            if (shop == null || !order.getShopId().equals(shop.getId())) {
                throw new BusinessException(ResultCode.FORBIDDEN);
            }
        }
        return enrichOrders(Collections.singletonList(order)).get(0);
    }

    @Override
    public PageResult<OrderVO> pageBuyer(Long userId, Integer pageNum, Integer pageSize, String status, String keyword) {
        return queryOrders(userId, null, pageNum, pageSize, status, keyword);
    }

    @Override
    public PageResult<OrderVO> pageSeller(Long sellerUserId, Integer pageNum, Integer pageSize, String status, String keyword) {
        Shop shop = shopMapper.selectOne(new LambdaQueryWrapper<Shop>().eq(Shop::getOwnerUserId, sellerUserId));
        if (shop == null) throw new BusinessException(ResultCode.SHOP_NOT_FOUND);
        return queryOrders(null, shop.getId(), pageNum, pageSize, status, keyword);
    }

    @Override
    public PageResult<OrderVO> pageAdmin(Integer pageNum, Integer pageSize, String status, String keyword) {
        return queryOrders(null, null, pageNum, pageSize, status, keyword);
    }

    private PageResult<OrderVO> queryOrders(Long userId, Long shopId, Integer pageNum, Integer pageSize, String status, String keyword) {
        LambdaQueryWrapper<TradeOrder> w = new LambdaQueryWrapper<>();
        if (userId != null) w.eq(TradeOrder::getUserId, userId);
        if (shopId != null) w.eq(TradeOrder::getShopId, shopId);
        if (StringUtils.hasText(status) && !"ALL".equalsIgnoreCase(status)) {
            w.eq(TradeOrder::getOrderStatus, status.trim().toUpperCase());
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            w.and(x -> x.like(TradeOrder::getOrderSn, kw)
                    .or().like(TradeOrder::getShopName, kw)
                    .or().like(TradeOrder::getReceiverName, kw));
        }
        w.orderByDesc(TradeOrder::getCreateTime);
        int pn = pageNum != null && pageNum > 0 ? pageNum : 1;
        int ps = pageSize != null && pageSize > 0 ? Math.min(pageSize, 100) : 10;
        Page<TradeOrder> page = tradeOrderMapper.selectPage(new Page<>(pn, ps), w);
        return PageResult.of(page, enrichOrders(page.getRecords()));
    }

    private List<OrderVO> enrichOrders(List<TradeOrder> orders) {
        if (orders == null || orders.isEmpty()) return new ArrayList<>();
        List<Long> orderIds = orders.stream().map(TradeOrder::getId).collect(Collectors.toList());
        Map<Long, List<OrderVO.OrderItemVO>> itemMap = orderItemMapper.selectList(
                        new LambdaQueryWrapper<OrderItem>().in(OrderItem::getOrderId, orderIds))
                .stream()
                .collect(Collectors.groupingBy(OrderItem::getOrderId,
                        Collectors.mapping(OrderConverter::toItemVO, Collectors.toList())));
        Map<Long, String> buyerMap = userMapper.selectList(null).stream()
                .collect(Collectors.toMap(User::getId, User::getUsername, (a, b) -> a));

        return orders.stream().map(o -> {
            OrderVO vo = OrderConverter.toVO(o);
            vo.setBuyerUsername(buyerMap.getOrDefault(o.getUserId(), "-"));
            vo.setItems(itemMap.getOrDefault(o.getId(), new ArrayList<>()));
            return vo;
        }).collect(Collectors.toList());
    }

    private LineItem buildLine(Long skuId, int quantity, Long seckillGoodsId) {
        GoodsSku sku = goodsSkuMapper.selectById(skuId);
        if (sku == null) throw new BusinessException(ResultCode.SKU_NOT_FOUND);
        Goods goods = goodsMapper.selectById(sku.getGoodsId());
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
        if (sku.getStock() < quantity) {
            throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH, goods.getName() + " 库存不足");
        }
        BigDecimal unitPrice = sku.getPrice();
        SeckillGoods sg = null;
        if (seckillGoodsId != null) {
            sg = seckillGoodsMapper.selectById(seckillGoodsId);
            if (sg == null || !sg.getSkuId().equals(skuId) || !"APPROVED".equalsIgnoreCase(sg.getAuditStatus())) {
                throw new BusinessException(ResultCode.SECKILL_NOT_FOUND);
            }
            SeckillActivity activity = seckillActivityMapper.selectById(sg.getActivityId());
            LocalDateTime now = LocalDateTime.now();
            if (activity == null || activity.getStatus() == null || activity.getStatus() != 1
                    || (activity.getStartTime() != null && now.isBefore(activity.getStartTime()))
                    || (activity.getEndTime() != null && now.isAfter(activity.getEndTime()))) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "秒杀活动未开始或已结束");
            }
            if (sg.getSoldCount() + quantity > sg.getSeckillStock()) {
                throw new BusinessException(ResultCode.STOCK_NOT_ENOUGH, "秒杀库存已抢光");
            }
            unitPrice = sg.getSeckillPrice();
        }
        return new LineItem(shop, goods, sku, quantity, unitPrice, sg);
    }

    private String generateOrderSn() {
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        int rand = ThreadLocalRandom.current().nextInt(1000, 9999);
        return "MS" + ts + rand;
    }
}
