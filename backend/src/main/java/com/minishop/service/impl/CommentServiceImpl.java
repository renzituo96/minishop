package com.minishop.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.minishop.common.exception.BusinessException;
import com.minishop.common.result.ResultCode;
import com.minishop.converter.ServiceFeedbackConverter;
import com.minishop.dto.CommentCreateDTO;
import com.minishop.entity.*;
import com.minishop.mapper.*;
import com.minishop.service.CommentService;
import com.minishop.vo.CommentVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    private final GoodsCommentMapper commentMapper;
    private final OrderItemMapper orderItemMapper;
    private final TradeOrderMapper tradeOrderMapper;
    private final UserMapper userMapper;
    private final ShopMapper shopMapper;
    private final GoodsMapper goodsMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(Long userId, CommentCreateDTO dto) {
        // 1. 业务校验：订单项存在、属于当前用户、未评价
        OrderItem item = orderItemMapper.selectById(dto.getOrderItemId());
        if (item == null) throw new BusinessException(ResultCode.ORDER_NOT_FOUND);
        TradeOrder order = tradeOrderMapper.selectById(item.getOrderId());
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        if (!"COMPLETED".equalsIgnoreCase(order.getOrderStatus())) {
            throw new BusinessException(ResultCode.ORDER_STATUS_INVALID, "仅已完成订单可发布评价");
        }
        if (item.getCommented() != null && item.getCommented() == 1) {
            throw new BusinessException(ResultCode.COMMENT_ALREADY_EXISTS);
        }

        User user = userMapper.selectById(userId);
        LocalDateTime now = LocalDateTime.now();

        // 2. 构建实体并持久化
        GoodsComment comment = new GoodsComment();
        comment.setOrderId(order.getId());
        comment.setOrderItemId(item.getId());
        comment.setGoodsId(item.getGoodsId());
        comment.setShopId(order.getShopId());
        comment.setUserId(userId);
        comment.setUserNickname(user != null ? user.getNickname() : "匿名用户");
        comment.setUserAvatar(user != null ? user.getAvatar() : "/images/avatars/buyer1.jpg");
        comment.setSpecText(item.getSpecText());
        comment.setRating(dto.getRating());
        comment.setContent(dto.getContent().trim());
        comment.setCreateTime(now);
        comment.setUpdateTime(now);
        comment.setDeleted(0);
        commentMapper.insert(comment);

        // 3. 标记订单项已评价
        item.setCommented(1);
        item.setUpdateTime(now);
        orderItemMapper.updateById(item);

        // 4. 返回主键
        return comment.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reply(Long sellerUserId, Long commentId, String replyContent) {
        if (!StringUtils.hasText(replyContent)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "回复内容不能为空");
        }
        String trimmed = replyContent.trim();
        if (trimmed.length() > 500) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "回复内容不能超过500字");
        }
        Shop shop = shopMapper.selectOne(new LambdaQueryWrapper<Shop>().eq(Shop::getOwnerUserId, sellerUserId));
        if (shop == null) throw new BusinessException(ResultCode.SHOP_NOT_FOUND);
        GoodsComment comment = commentMapper.selectById(commentId);
        if (comment == null || !comment.getShopId().equals(shop.getId())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "评价不存在");
        }
        comment.setReplyContent(trimmed);
        comment.setReplyTime(LocalDateTime.now());
        comment.setUpdateTime(LocalDateTime.now());
        commentMapper.updateById(comment);
    }

    @Override
    public List<CommentVO> listByGoods(Long goodsId) {
        return enrich(commentMapper.selectList(
                new LambdaQueryWrapper<GoodsComment>()
                        .eq(GoodsComment::getGoodsId, goodsId)
                        .orderByDesc(GoodsComment::getCreateTime)));
    }

    @Override
    public List<CommentVO> listBySeller(Long sellerUserId) {
        Shop shop = shopMapper.selectOne(new LambdaQueryWrapper<Shop>().eq(Shop::getOwnerUserId, sellerUserId));
        if (shop == null) throw new BusinessException(ResultCode.SHOP_NOT_FOUND);
        return enrich(commentMapper.selectList(
                new LambdaQueryWrapper<GoodsComment>()
                        .eq(GoodsComment::getShopId, shop.getId())
                        .orderByDesc(GoodsComment::getCreateTime)));
    }

    @Override
    public List<CommentVO> listByUser(Long userId) {
        return enrich(commentMapper.selectList(
                new LambdaQueryWrapper<GoodsComment>()
                        .eq(GoodsComment::getUserId, userId)
                        .orderByDesc(GoodsComment::getCreateTime)));
    }

    private List<CommentVO> enrich(List<GoodsComment> list) {
        Map<Long, String> goodsMap = goodsMapper.selectList(null).stream()
                .collect(Collectors.toMap(Goods::getId, Goods::getName, (a, b) -> a));
        return list.stream().map(c -> {
            CommentVO vo = ServiceFeedbackConverter.toCommentVO(c);
            vo.setGoodsName(goodsMap.getOrDefault(c.getGoodsId(), "-"));
            return vo;
        }).collect(Collectors.toList());
    }
}
