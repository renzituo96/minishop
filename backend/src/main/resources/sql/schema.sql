SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS `shop` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `shop`;

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `user_favorite`;
DROP TABLE IF EXISTS `home_banner`;
DROP TABLE IF EXISTS `seckill_goods`;
DROP TABLE IF EXISTS `seckill_activity`;
DROP TABLE IF EXISTS `user_coupon`;
DROP TABLE IF EXISTS `coupon`;
DROP TABLE IF EXISTS `goods_comment`;
DROP TABLE IF EXISTS `after_sale`;
DROP TABLE IF EXISTS `order_item`;
DROP TABLE IF EXISTS `trade_order`;
DROP TABLE IF EXISTS `user_address`;
DROP TABLE IF EXISTS `cart_item`;
DROP TABLE IF EXISTS `goods_sku`;
DROP TABLE IF EXISTS `goods`;
DROP TABLE IF EXISTS `brand`;
DROP TABLE IF EXISTS `category`;
DROP TABLE IF EXISTS `shop`;
DROP TABLE IF EXISTS `sys_user`;

-- 1. 系统用户表（严格兼容三层架构示例表 sys_user）
CREATE TABLE `sys_user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `username` VARCHAR(64) NOT NULL COMMENT '用户名',
    `password` VARCHAR(255) NOT NULL COMMENT '密码(BCrypt)',
    `nickname` VARCHAR(64) NOT NULL COMMENT '昵称',
    `role` VARCHAR(20) NOT NULL DEFAULT 'BUYER' COMMENT '角色: BUYER/SELLER/ADMIN',
    `phone` VARCHAR(32) DEFAULT NULL COMMENT '手机号',
    `email` VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    `avatar` VARCHAR(512) DEFAULT NULL COMMENT '头像',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 1启用 0禁用',
    `balance` DECIMAL(12, 2) NOT NULL DEFAULT 0.00 COMMENT '账户余额',
    `points` INT NOT NULL DEFAULT 0 COMMENT '积分',
    `token_version` INT NOT NULL DEFAULT 0 COMMENT '令牌版本号',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0未删 1已删',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_sys_user_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户表';

-- 2. 店铺表
CREATE TABLE `shop` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '店铺ID',
    `owner_user_id` BIGINT NOT NULL COMMENT '店主用户ID',
    `shop_name` VARCHAR(100) NOT NULL COMMENT '店铺名称',
    `logo` VARCHAR(512) DEFAULT NULL COMMENT '店铺LOGO',
    `description` VARCHAR(500) DEFAULT NULL COMMENT '店铺简介',
    `contact_phone` VARCHAR(32) DEFAULT NULL COMMENT '联系电话',
    `province` VARCHAR(50) DEFAULT NULL COMMENT '省',
    `city` VARCHAR(50) DEFAULT NULL COMMENT '市',
    `address` VARCHAR(255) DEFAULT NULL COMMENT '详细地址',
    `self_operated` TINYINT NOT NULL DEFAULT 0 COMMENT '是否自营: 1是 0否',
    `audit_status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '审核状态: PENDING/APPROVED/REJECTED',
    `audit_remark` VARCHAR(255) DEFAULT NULL COMMENT '审核备注',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '营业状态: 1营业 0关闭',
    `description_score` DECIMAL(2, 1) NOT NULL DEFAULT 4.9 COMMENT '描述评分',
    `service_score` DECIMAL(2, 1) NOT NULL DEFAULT 4.9 COMMENT '服务评分',
    `delivery_score` DECIMAL(2, 1) NOT NULL DEFAULT 4.9 COMMENT '物流评分',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_shop_owner` (`owner_user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='店铺表';

-- 3. 商品分类表
CREATE TABLE `category` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '分类ID',
    `parent_id` BIGINT NOT NULL DEFAULT 0 COMMENT '父分类ID',
    `name` VARCHAR(64) NOT NULL COMMENT '分类名称',
    `icon` VARCHAR(100) DEFAULT NULL COMMENT '图标标识',
    `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 1启用 0禁用',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_category_parent` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品分类表';

-- 4. 品牌表
CREATE TABLE `brand` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '品牌ID',
    `name` VARCHAR(64) NOT NULL COMMENT '品牌名称',
    `logo` VARCHAR(512) DEFAULT NULL COMMENT '品牌LOGO',
    `description` VARCHAR(255) DEFAULT NULL COMMENT '品牌简介',
    `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 1启用 0禁用',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品品牌表';

-- 5. 商品SPU表
CREATE TABLE `goods` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '商品ID',
    `shop_id` BIGINT NOT NULL COMMENT '所属店铺ID',
    `category_id` BIGINT NOT NULL COMMENT '分类ID',
    `brand_id` BIGINT DEFAULT NULL COMMENT '品牌ID',
    `name` VARCHAR(200) NOT NULL COMMENT '商品名称',
    `subtitle` VARCHAR(255) DEFAULT NULL COMMENT '商品卖点副标题',
    `main_image` VARCHAR(512) DEFAULT NULL COMMENT '商品主图',
    `gallery_images` TEXT DEFAULT NULL COMMENT '商品图集JSON',
    `detail_html` LONGTEXT DEFAULT NULL COMMENT '商品详情描述',
    `price` DECIMAL(12, 2) NOT NULL COMMENT '销售最低价',
    `original_price` DECIMAL(12, 2) DEFAULT NULL COMMENT '市场划线价',
    `stock` INT NOT NULL DEFAULT 0 COMMENT '总库存',
    `sales_count` INT NOT NULL DEFAULT 0 COMMENT '累计销量',
    `market_enable` TINYINT NOT NULL DEFAULT 1 COMMENT '上下架: 1上架 0下架',
    `audit_status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '审核状态: PENDING/APPROVED/REJECTED',
    `audit_remark` VARCHAR(255) DEFAULT NULL COMMENT '审核备注',
    `is_hot` TINYINT NOT NULL DEFAULT 0 COMMENT '是否热销推荐',
    `is_new` TINYINT NOT NULL DEFAULT 0 COMMENT '是否新品推荐',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_goods_shop` (`shop_id`),
    KEY `idx_goods_category` (`category_id`),
    KEY `idx_goods_brand` (`brand_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品SPU表';

-- 6. 商品SKU表
CREATE TABLE `goods_sku` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'SKU ID',
    `goods_id` BIGINT NOT NULL COMMENT '商品ID',
    `sku_code` VARCHAR(64) NOT NULL COMMENT 'SKU编码',
    `spec_text` VARCHAR(255) NOT NULL COMMENT '规格文案',
    `spec_json` TEXT DEFAULT NULL COMMENT '规格JSON',
    `image` VARCHAR(512) DEFAULT NULL COMMENT 'SKU图片',
    `price` DECIMAL(12, 2) NOT NULL COMMENT 'SKU价格',
    `original_price` DECIMAL(12, 2) DEFAULT NULL COMMENT 'SKU划线价',
    `stock` INT NOT NULL DEFAULT 0 COMMENT 'SKU库存',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_sku_goods` (`goods_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品SKU表';

-- 7. 购物车表
CREATE TABLE `cart_item` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '购物车ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `shop_id` BIGINT NOT NULL COMMENT '店铺ID',
    `goods_id` BIGINT NOT NULL COMMENT '商品ID',
    `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
    `quantity` INT NOT NULL DEFAULT 1 COMMENT '数量',
    `checked` TINYINT NOT NULL DEFAULT 1 COMMENT '是否勾选: 1是 0否',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_cart_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='购物车表';

-- 8. 收货地址表
CREATE TABLE `user_address` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '地址ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `receiver_name` VARCHAR(64) NOT NULL COMMENT '收货人姓名',
    `receiver_phone` VARCHAR(32) NOT NULL COMMENT '收货人手机',
    `province` VARCHAR(50) NOT NULL COMMENT '省',
    `city` VARCHAR(50) NOT NULL COMMENT '市',
    `district` VARCHAR(50) NOT NULL COMMENT '区/县',
    `detail_address` VARCHAR(255) NOT NULL COMMENT '详细地址',
    `tag` VARCHAR(20) DEFAULT NULL COMMENT '标签: 家/公司/学校',
    `is_default` TINYINT NOT NULL DEFAULT 0 COMMENT '是否默认: 1是 0否',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_address_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='收货地址表';

-- 9. 交易订单主表
CREATE TABLE `trade_order` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '订单ID',
    `order_sn` VARCHAR(64) NOT NULL COMMENT '订单编号',
    `user_id` BIGINT NOT NULL COMMENT '买家用户ID',
    `shop_id` BIGINT NOT NULL COMMENT '店铺ID',
    `shop_name` VARCHAR(100) NOT NULL COMMENT '店铺名称快照',
    `total_amount` DECIMAL(12, 2) NOT NULL COMMENT '商品总金额',
    `discount_amount` DECIMAL(12, 2) NOT NULL DEFAULT 0.00 COMMENT '优惠券抵扣金额',
    `freight_amount` DECIMAL(12, 2) NOT NULL DEFAULT 0.00 COMMENT '运费',
    `pay_amount` DECIMAL(12, 2) NOT NULL COMMENT '实付金额',
    `user_coupon_id` BIGINT DEFAULT NULL COMMENT '使用的用户优惠券ID',
    `pay_method` VARCHAR(32) DEFAULT NULL COMMENT '支付方式: BALANCE/WECHAT/ALIPAY',
    `order_status` VARCHAR(32) NOT NULL DEFAULT 'WAIT_PAY' COMMENT '状态: WAIT_PAY/WAIT_SHIP/WAIT_RECEIVE/COMPLETED/CANCELLED/AFTER_SALE',
    `receiver_name` VARCHAR(64) NOT NULL COMMENT '收货人',
    `receiver_phone` VARCHAR(32) NOT NULL COMMENT '收货电话',
    `receiver_address` VARCHAR(350) NOT NULL COMMENT '收货完整地址',
    `buyer_remark` VARCHAR(255) DEFAULT NULL COMMENT '买家留言',
    `logistics_company` VARCHAR(64) DEFAULT NULL COMMENT '物流公司',
    `tracking_no` VARCHAR(64) DEFAULT NULL COMMENT '物流单号',
    `pay_time` DATETIME DEFAULT NULL COMMENT '支付时间',
    `ship_time` DATETIME DEFAULT NULL COMMENT '发货时间',
    `receive_time` DATETIME DEFAULT NULL COMMENT '确认收货时间',
    `cancel_time` DATETIME DEFAULT NULL COMMENT '取消时间',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_sn` (`order_sn`),
    KEY `idx_order_user` (`user_id`),
    KEY `idx_order_shop` (`shop_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='交易订单表';

-- 10. 订单明细表
CREATE TABLE `order_item` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '明细ID',
    `order_id` BIGINT NOT NULL COMMENT '订单ID',
    `order_sn` VARCHAR(64) NOT NULL COMMENT '订单编号',
    `goods_id` BIGINT NOT NULL COMMENT '商品ID',
    `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
    `seckill_goods_id` BIGINT DEFAULT NULL COMMENT '来源秒杀商品ID',
    `goods_name` VARCHAR(200) NOT NULL COMMENT '商品名称快照',
    `goods_image` VARCHAR(512) DEFAULT NULL COMMENT '商品图片快照',
    `spec_text` VARCHAR(255) DEFAULT NULL COMMENT '规格文案快照',
    `unit_price` DECIMAL(12, 2) NOT NULL COMMENT '成交单价',
    `quantity` INT NOT NULL COMMENT '购买数量',
    `subtotal_amount` DECIMAL(12, 2) NOT NULL COMMENT '小计金额',
    `commented` TINYINT NOT NULL DEFAULT 0 COMMENT '是否已评价: 1是 0否',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_item_order` (`order_id`),
    KEY `idx_item_goods` (`goods_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单明细表';

-- 11. 售后单表
CREATE TABLE `after_sale` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '售后ID',
    `service_sn` VARCHAR(64) NOT NULL COMMENT '售后单号',
    `order_id` BIGINT NOT NULL COMMENT '关联订单ID',
    `order_sn` VARCHAR(64) NOT NULL COMMENT '关联订单号',
    `user_id` BIGINT NOT NULL COMMENT '买家用户ID',
    `shop_id` BIGINT NOT NULL COMMENT '店铺ID',
    `service_type` VARCHAR(20) NOT NULL COMMENT '类型: REFUND_ONLY/RETURN_REFUND',
    `refund_amount` DECIMAL(12, 2) NOT NULL COMMENT '申请退款金额',
    `reason` VARCHAR(255) NOT NULL COMMENT '售后原因',
    `description` VARCHAR(500) DEFAULT NULL COMMENT '问题描述',
    `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '状态: PENDING/APPROVED/REJECTED/COMPLETED',
    `origin_order_status` VARCHAR(32) DEFAULT NULL COMMENT '申请售后前原订单状态',
    `seller_remark` VARCHAR(255) DEFAULT NULL COMMENT '商家处理备注',
    `handle_time` DATETIME DEFAULT NULL COMMENT '处理时间',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_after_sale_sn` (`service_sn`),
    KEY `idx_after_sale_order` (`order_id`),
    KEY `idx_after_sale_shop` (`shop_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='售后服务单表';

-- 12. 商品评价表
CREATE TABLE `goods_comment` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '评价ID',
    `order_id` BIGINT NOT NULL COMMENT '订单ID',
    `order_item_id` BIGINT NOT NULL COMMENT '订单明细ID',
    `goods_id` BIGINT NOT NULL COMMENT '商品ID',
    `shop_id` BIGINT NOT NULL COMMENT '店铺ID',
    `user_id` BIGINT NOT NULL COMMENT '评价人ID',
    `user_nickname` VARCHAR(64) NOT NULL COMMENT '评价人昵称',
    `user_avatar` VARCHAR(512) DEFAULT NULL COMMENT '评价人头像',
    `spec_text` VARCHAR(255) DEFAULT NULL COMMENT '购买规格',
    `rating` TINYINT NOT NULL DEFAULT 5 COMMENT '评分1-5',
    `content` VARCHAR(1000) NOT NULL COMMENT '评价内容',
    `reply_content` VARCHAR(500) DEFAULT NULL COMMENT '商家回复',
    `reply_time` DATETIME DEFAULT NULL COMMENT '回复时间',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_comment_goods` (`goods_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品评价表';

-- 13. 优惠券模板表
CREATE TABLE `coupon` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '优惠券ID',
    `shop_id` BIGINT NOT NULL DEFAULT 0 COMMENT '店铺ID(0代表平台券)',
    `title` VARCHAR(100) NOT NULL COMMENT '优惠券名称',
    `discount_amount` DECIMAL(10, 2) NOT NULL COMMENT '减免金额',
    `min_spend` DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '使用门槛金额',
    `total_count` INT NOT NULL DEFAULT 100 COMMENT '发行总量',
    `received_count` INT NOT NULL DEFAULT 0 COMMENT '已领取数量',
    `start_time` DATETIME NOT NULL COMMENT '生效时间',
    `end_time` DATETIME NOT NULL COMMENT '失效时间',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 1生效 0停用',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_coupon_shop` (`shop_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='优惠券模板表';

-- 14. 用户优惠券表
CREATE TABLE `user_coupon` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户领券ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `coupon_id` BIGINT NOT NULL COMMENT '优惠券模板ID',
    `shop_id` BIGINT NOT NULL DEFAULT 0 COMMENT '店铺ID(0代表平台券)',
    `title` VARCHAR(100) NOT NULL COMMENT '券名称快照',
    `discount_amount` DECIMAL(10, 2) NOT NULL COMMENT '减免金额',
    `min_spend` DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '使用门槛',
    `status` VARCHAR(20) NOT NULL DEFAULT 'UNUSED' COMMENT '状态: UNUSED/USED/EXPIRED',
    `used_order_id` BIGINT DEFAULT NULL COMMENT '核销订单ID',
    `used_time` DATETIME DEFAULT NULL COMMENT '使用时间',
    `end_time` DATETIME NOT NULL COMMENT '失效时间',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_ucoupon_user` (`user_id`),
    UNIQUE KEY `uk_user_coupon` (`user_id`, `coupon_id`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户优惠券表';

-- 15. 秒杀活动表
CREATE TABLE `seckill_activity` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '活动ID',
    `title` VARCHAR(100) NOT NULL COMMENT '活动标题',
    `time_slot` VARCHAR(20) NOT NULL COMMENT '场次时间段',
    `start_time` DATETIME NOT NULL COMMENT '开始时间',
    `end_time` DATETIME NOT NULL COMMENT '结束时间',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 1开启 0关闭',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='秒杀活动表';

-- 16. 秒杀商品表
CREATE TABLE `seckill_goods` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '秒杀商品ID',
    `activity_id` BIGINT NOT NULL COMMENT '活动ID',
    `goods_id` BIGINT NOT NULL COMMENT '商品ID',
    `sku_id` BIGINT NOT NULL COMMENT 'SKU ID',
    `shop_id` BIGINT NOT NULL COMMENT '店铺ID',
    `seckill_price` DECIMAL(12, 2) NOT NULL COMMENT '秒杀价',
    `seckill_stock` INT NOT NULL DEFAULT 20 COMMENT '秒杀库存',
    `sold_count` INT NOT NULL DEFAULT 0 COMMENT '已抢数量',
    `audit_status` VARCHAR(20) NOT NULL DEFAULT 'APPROVED' COMMENT '审核状态',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_seckill_activity` (`activity_id`),
    KEY `idx_seckill_goods` (`goods_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='秒杀商品表';

-- 17. 首页轮播/楼层装修表
CREATE TABLE `home_banner` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '装修项ID',
    `title` VARCHAR(100) NOT NULL COMMENT '主标题',
    `subtitle` VARCHAR(200) DEFAULT NULL COMMENT '副标题',
    `image_url` VARCHAR(512) NOT NULL COMMENT '图片地址',
    `link_url` VARCHAR(255) DEFAULT NULL COMMENT '跳转链接',
    `position` VARCHAR(32) NOT NULL DEFAULT 'HERO_BANNER' COMMENT '位置: HERO_BANNER/PROMO_CARD',
    `bg_color` VARCHAR(32) DEFAULT NULL COMMENT '背景主题色',
    `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 1启用 0隐藏',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='首页轮播与楼层配置表';

-- 18. 用户收藏表
CREATE TABLE `user_favorite` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '收藏ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `goods_id` BIGINT NOT NULL COMMENT '商品ID',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `deleted` TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_favorite_user_goods` (`user_id`, `goods_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户商品收藏表';

SET FOREIGN_KEY_CHECKS = 1;
