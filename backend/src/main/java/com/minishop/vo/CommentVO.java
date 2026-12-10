package com.minishop.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CommentVO {
    private Long id;
    private Long orderId;
    private Long orderItemId;
    private Long goodsId;
    private String goodsName;
    private Long shopId;
    private Long userId;
    private String userNickname;
    private String userAvatar;
    private String specText;
    private Integer rating;
    private String content;
    private String replyContent;
    private LocalDateTime replyTime;
    private LocalDateTime createTime;
}
