package com.minishop.common.result;

import lombok.Getter;

@Getter
public enum ResultCode {

    SUCCESS(200, "操作成功"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无权限执行该操作"),
    NOT_FOUND(404, "资源不存在"),
    METHOD_NOT_ALLOWED(405, "不支持的请求方法"),
    TOO_MANY_REQUESTS(429, "请求过于频繁，请稍后再试"),
    SYSTEM_ERROR(500, "系统内部异常"),

    // 用户模块（严格对齐三层架构流程示例）
    USERNAME_EXISTS(1001, "用户名已存在"),
    USER_NOT_FOUND(1002, "用户不存在"),
    INVALID_CREDENTIALS(1003, "用户名或密码错误"),
    USER_DISABLED(1004, "账号已被禁用"),

    // 店铺模块
    SHOP_NOT_FOUND(2001, "店铺不存在"),
    SHOP_ALREADY_EXISTS(2002, "该账号已拥有店铺"),
    SHOP_NOT_APPROVED(2003, "店铺尚未通过审核或已关闭"),

    // 分类、品牌、商品模块
    CATEGORY_NOT_FOUND(3001, "商品分类不存在"),
    CATEGORY_NAME_EXISTS(3002, "同级分类名称已存在"),
    BRAND_NOT_FOUND(3003, "商品品牌不存在"),
    BRAND_NAME_EXISTS(3004, "品牌名称已存在"),
    GOODS_NOT_FOUND(3005, "商品不存在"),
    SKU_NOT_FOUND(3006, "商品规格不存在"),
    STOCK_NOT_ENOUGH(3007, "商品库存不足"),
    GOODS_OFF_SHELF(3008, "商品已下架或未通过审核"),
    CATEGORY_HAS_CHILDREN(3009, "该分类下存在子分类，请先删除或迁移子分类"),
    CATEGORY_IN_USE(3010, "该分类下存在关联商品，无法删除"),

    // 购物车、地址、订单模块
    CART_ITEM_NOT_FOUND(4001, "购物车商品不存在"),
    CART_EMPTY(4002, "请先选择需要结算的商品"),
    ADDRESS_NOT_FOUND(4003, "收货地址不存在"),
    ORDER_NOT_FOUND(4004, "订单不存在"),
    ORDER_STATUS_INVALID(4005, "当前订单状态不支持此操作"),
    BALANCE_NOT_ENOUGH(4006, "账户余额不足"),

    // 售后与评价模块
    AFTER_SALE_NOT_FOUND(5001, "售后单不存在"),
    AFTER_SALE_EXISTS(5002, "该订单已有进行中的售后申请"),
    COMMENT_ALREADY_EXISTS(5003, "该订单商品已评价"),

    // 营销与首页装修模块
    COUPON_NOT_FOUND(6001, "优惠券不存在"),
    COUPON_UNAVAILABLE(6002, "优惠券不可用或已领完"),
    COUPON_ALREADY_RECEIVED(6003, "您已领取过该优惠券"),
    SECKILL_NOT_FOUND(6004, "秒杀活动或秒杀商品不存在"),
    BANNER_NOT_FOUND(6005, "首页配置项不存在");

    private final Integer code;
    private final String message;

    ResultCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }
}
