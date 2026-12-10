package com.minishop.converter;

import com.minishop.entity.OrderItem;
import com.minishop.entity.TradeOrder;
import com.minishop.vo.OrderVO;

public final class OrderConverter {

    private OrderConverter() {
    }

    public static OrderVO toVO(TradeOrder order) {
        if (order == null) return null;
        OrderVO vo = new OrderVO();
        vo.setId(order.getId());
        vo.setOrderSn(order.getOrderSn());
        vo.setUserId(order.getUserId());
        vo.setShopId(order.getShopId());
        vo.setShopName(order.getShopName());
        vo.setTotalAmount(order.getTotalAmount());
        vo.setDiscountAmount(order.getDiscountAmount());
        vo.setFreightAmount(order.getFreightAmount());
        vo.setPayAmount(order.getPayAmount());
        vo.setPayMethod(order.getPayMethod());
        vo.setOrderStatus(order.getOrderStatus());
        vo.setReceiverName(order.getReceiverName());
        vo.setReceiverPhone(order.getReceiverPhone());
        vo.setReceiverAddress(order.getReceiverAddress());
        vo.setBuyerRemark(order.getBuyerRemark());
        vo.setLogisticsCompany(order.getLogisticsCompany());
        vo.setTrackingNo(order.getTrackingNo());
        vo.setPayTime(order.getPayTime());
        vo.setShipTime(order.getShipTime());
        vo.setReceiveTime(order.getReceiveTime());
        vo.setCancelTime(order.getCancelTime());
        vo.setCreateTime(order.getCreateTime());
        return vo;
    }

    public static OrderVO.OrderItemVO toItemVO(OrderItem item) {
        if (item == null) return null;
        OrderVO.OrderItemVO vo = new OrderVO.OrderItemVO();
        vo.setId(item.getId());
        vo.setOrderId(item.getOrderId());
        vo.setGoodsId(item.getGoodsId());
        vo.setSkuId(item.getSkuId());
        vo.setGoodsName(item.getGoodsName());
        vo.setGoodsImage(item.getGoodsImage());
        vo.setSpecText(item.getSpecText());
        vo.setUnitPrice(item.getUnitPrice());
        vo.setQuantity(item.getQuantity());
        vo.setSubtotalAmount(item.getSubtotalAmount());
        vo.setCommented(item.getCommented());
        return vo;
    }
}
