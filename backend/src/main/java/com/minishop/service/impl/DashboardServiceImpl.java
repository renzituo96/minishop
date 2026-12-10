package com.minishop.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.minishop.common.exception.BusinessException;
import com.minishop.common.result.ResultCode;
import com.minishop.converter.ShopConverter;
import com.minishop.entity.*;
import com.minishop.mapper.*;
import com.minishop.service.DashboardService;
import com.minishop.vo.DashboardVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final GoodsMapper goodsMapper;
    private final UserMapper userMapper;
    private final TradeOrderMapper tradeOrderMapper;
    private final ShopMapper shopMapper;
    private final AfterSaleMapper afterSaleMapper;
    private final GoodsCommentMapper commentMapper;

    @Override
    public DashboardVO.AdminDashboardVO getAdminDashboard() {
        DashboardVO.AdminDashboardVO vo = new DashboardVO.AdminDashboardVO();
        List<Goods> allGoods = goodsMapper.selectList(null);
        List<Shop> allShops = shopMapper.selectList(null);
        List<TradeOrder> allOrders = tradeOrderMapper.selectList(null);

        vo.setGoodsCount((long) allGoods.size());
        vo.setMemberCount(userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getRole, "BUYER")));
        vo.setOrderCount((long) allOrders.size());
        vo.setShopCount((long) allShops.size());

        vo.setWaitAuditGoodsCount(allGoods.stream().filter(g -> "PENDING".equalsIgnoreCase(g.getAuditStatus())).count());
        vo.setWaitAuditShopCount(allShops.stream().filter(s -> "PENDING".equalsIgnoreCase(s.getAuditStatus())).count());
        vo.setWaitHandleAfterSaleCount(afterSaleMapper.selectCount(
                new LambdaQueryWrapper<AfterSale>().eq(AfterSale::getStatus, "PENDING")));
        vo.setCommentCount(commentMapper.selectCount(null));

        LocalDate today = LocalDate.now();
        List<TradeOrder> validOrders = allOrders.stream()
                .filter(o -> !"CANCELLED".equalsIgnoreCase(o.getOrderStatus()))
                .collect(Collectors.toList());

        long todayCnt = validOrders.stream()
                .filter(o -> o.getCreateTime() != null && o.getCreateTime().toLocalDate().equals(today))
                .count();
        BigDecimal todayAmount = validOrders.stream()
                .filter(o -> o.getCreateTime() != null && o.getCreateTime().toLocalDate().equals(today))
                .map(TradeOrder::getPayAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalGmv = validOrders.stream()
                .map(TradeOrder::getPayAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        vo.setTodayOrderCount(todayCnt);
        vo.setTodayOrderAmount(todayAmount);
        vo.setTotalGmv(totalGmv);

        // 近7日趋势
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM-dd");
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            vo.getTrendDates().add(day.format(fmt));
            List<TradeOrder> dayOrders = validOrders.stream()
                    .filter(o -> o.getCreateTime() != null && o.getCreateTime().toLocalDate().equals(day))
                    .collect(Collectors.toList());
            vo.getTrendOrderCounts().add(dayOrders.size());
            vo.getTrendTurnoverAmounts().add(dayOrders.stream()
                    .map(TradeOrder::getPayAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            vo.getTrendVisits().add(120 + dayOrders.size() * 68 + (6 - i) * 19);
        }

        // 热销商品 Top 5
        Map<Long, String> shopNameMap = allShops.stream()
                .collect(Collectors.toMap(Shop::getId, Shop::getShopName, (a, b) -> a));
        vo.setHotGoods(allGoods.stream()
                .sorted(Comparator.comparing(Goods::getSalesCount, Comparator.nullsFirst(Comparator.reverseOrder())))
                .limit(5)
                .map(g -> {
                    DashboardVO.HotGoodsItem item = new DashboardVO.HotGoodsItem();
                    item.setId(g.getId());
                    item.setGoodsName(g.getName());
                    item.setShopName(shopNameMap.getOrDefault(g.getShopId(), "-"));
                    item.setSalesCount(g.getSalesCount());
                    item.setPrice(g.getPrice());
                    return item;
                })
                .collect(Collectors.toList()));

        // 热门店铺 Top 5
        Map<Long, List<TradeOrder>> ordersByShop = validOrders.stream()
                .collect(Collectors.groupingBy(TradeOrder::getShopId));
        vo.setHotShops(allShops.stream()
                .map(s -> {
                    List<TradeOrder> list = ordersByShop.getOrDefault(s.getId(), Collections.emptyList());
                    DashboardVO.HotShopItem item = new DashboardVO.HotShopItem();
                    item.setId(s.getId());
                    item.setShopName(s.getShopName());
                    item.setOrderCount((long) list.size());
                    item.setTurnover(list.stream().map(TradeOrder::getPayAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
                    return item;
                })
                .sorted(Comparator.comparing(DashboardVO.HotShopItem::getTurnover).reversed())
                .limit(5)
                .collect(Collectors.toList()));

        return vo;
    }

    @Override
    public DashboardVO.SellerDashboardVO getSellerDashboard(Long sellerUserId) {
        Shop shop = shopMapper.selectOne(new LambdaQueryWrapper<Shop>().eq(Shop::getOwnerUserId, sellerUserId));
        if (shop == null) throw new BusinessException(ResultCode.SHOP_NOT_FOUND);

        DashboardVO.SellerDashboardVO vo = new DashboardVO.SellerDashboardVO();
        vo.setShop(ShopConverter.toVO(shop));

        List<Goods> shopGoods = goodsMapper.selectList(
                new LambdaQueryWrapper<Goods>().eq(Goods::getShopId, shop.getId()));
        vo.setMarketGoodsCount(shopGoods.stream()
                .filter(g -> g.getMarketEnable() == 1 && "APPROVED".equalsIgnoreCase(g.getAuditStatus())).count());
        vo.setOffShelfGoodsCount(shopGoods.stream().filter(g -> g.getMarketEnable() == 0).count());
        vo.setWaitAuditGoodsCount(shopGoods.stream().filter(g -> "PENDING".equalsIgnoreCase(g.getAuditStatus())).count());

        List<TradeOrder> shopOrders = tradeOrderMapper.selectList(
                new LambdaQueryWrapper<TradeOrder>().eq(TradeOrder::getShopId, shop.getId()));
        vo.setAllOrdersCount((long) shopOrders.size());
        vo.setWaitPayCount(shopOrders.stream().filter(o -> "WAIT_PAY".equalsIgnoreCase(o.getOrderStatus())).count());
        vo.setWaitShipCount(shopOrders.stream().filter(o -> "WAIT_SHIP".equalsIgnoreCase(o.getOrderStatus())).count());
        vo.setWaitReceiveCount(shopOrders.stream().filter(o -> "WAIT_RECEIVE".equalsIgnoreCase(o.getOrderStatus())).count());
        vo.setCompletedCount(shopOrders.stream().filter(o -> "COMPLETED".equalsIgnoreCase(o.getOrderStatus())).count());
        vo.setAfterSaleCount(shopOrders.stream().filter(o -> "AFTER_SALE".equalsIgnoreCase(o.getOrderStatus())).count());

        vo.setPendingAfterSaleCount(afterSaleMapper.selectCount(
                new LambdaQueryWrapper<AfterSale>()
                        .eq(AfterSale::getShopId, shop.getId())
                        .eq(AfterSale::getStatus, "PENDING")));
        vo.setCommentCount(commentMapper.selectCount(
                new LambdaQueryWrapper<GoodsComment>().eq(GoodsComment::getShopId, shop.getId())));

        LocalDate today = LocalDate.now();
        List<TradeOrder> valid = shopOrders.stream()
                .filter(o -> !"CANCELLED".equalsIgnoreCase(o.getOrderStatus()))
                .collect(Collectors.toList());
        vo.setTotalRevenue(valid.stream().map(TradeOrder::getPayAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
        vo.setTodayRevenue(valid.stream()
                .filter(o -> o.getCreateTime() != null && o.getCreateTime().toLocalDate().equals(today))
                .map(TradeOrder::getPayAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add));

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM-dd");
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            vo.getTrendDates().add(day.format(fmt));
            List<TradeOrder> dayList = valid.stream()
                    .filter(o -> o.getCreateTime() != null && o.getCreateTime().toLocalDate().equals(day))
                    .collect(Collectors.toList());
            vo.getTrendOrderCounts().add(dayList.size());
            vo.getTrendTurnoverAmounts().add(dayList.stream()
                    .map(TradeOrder::getPayAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
        }

        return vo;
    }
}
