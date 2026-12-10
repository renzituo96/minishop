package com.minishop.converter;

import com.minishop.entity.AfterSale;
import com.minishop.entity.GoodsComment;
import com.minishop.vo.AfterSaleVO;
import com.minishop.vo.CommentVO;

public final class ServiceFeedbackConverter {

    private ServiceFeedbackConverter() {
    }

    public static AfterSaleVO toAfterSaleVO(AfterSale entity) {
        if (entity == null) return null;
        AfterSaleVO vo = new AfterSaleVO();
        vo.setId(entity.getId());
        vo.setServiceSn(entity.getServiceSn());
        vo.setOrderId(entity.getOrderId());
        vo.setOrderSn(entity.getOrderSn());
        vo.setUserId(entity.getUserId());
        vo.setShopId(entity.getShopId());
        vo.setServiceType(entity.getServiceType());
        vo.setRefundAmount(entity.getRefundAmount());
        vo.setReason(entity.getReason());
        vo.setDescription(entity.getDescription());
        vo.setStatus(entity.getStatus());
        vo.setSellerRemark(entity.getSellerRemark());
        vo.setHandleTime(entity.getHandleTime());
        vo.setCreateTime(entity.getCreateTime());
        return vo;
    }

    public static CommentVO toCommentVO(GoodsComment entity) {
        if (entity == null) return null;
        CommentVO vo = new CommentVO();
        vo.setId(entity.getId());
        vo.setOrderId(entity.getOrderId());
        vo.setOrderItemId(entity.getOrderItemId());
        vo.setGoodsId(entity.getGoodsId());
        vo.setShopId(entity.getShopId());
        vo.setUserId(entity.getUserId());
        vo.setUserNickname(entity.getUserNickname());
        vo.setUserAvatar(entity.getUserAvatar());
        vo.setSpecText(entity.getSpecText());
        vo.setRating(entity.getRating());
        vo.setContent(entity.getContent());
        vo.setReplyContent(entity.getReplyContent());
        vo.setReplyTime(entity.getReplyTime());
        vo.setCreateTime(entity.getCreateTime());
        return vo;
    }
}
