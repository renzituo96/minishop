package com.minishop.service;

import com.minishop.dto.CommentCreateDTO;
import com.minishop.vo.CommentVO;

import java.util.List;

public interface CommentService {
    Long create(Long userId, CommentCreateDTO dto);
    void reply(Long sellerUserId, Long commentId, String replyContent);
    List<CommentVO> listByGoods(Long goodsId);
    List<CommentVO> listBySeller(Long sellerUserId);
    List<CommentVO> listByUser(Long userId);
}
