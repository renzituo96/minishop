SET NAMES utf8mb4;
USE `shop`;

-- 默认密码明文均为: 123456 (BCrypt 10 rounds)
-- 1. 初始化用户（平台管理员、两位商家、两位买家、一位待审开店买家）
INSERT INTO `sys_user` (`id`, `username`, `password`, `nickname`, `role`, `phone`, `email`, `avatar`, `status`, `balance`, `points`, `create_time`, `update_time`, `deleted`) VALUES
(1, 'admin', '$2a$10$nmad9Rz1UMBzPLcndUFvyeU8WRNlxE5sCs1qZAXSSXpB89JNJDyv2', '平台超级管理员', 'ADMIN', '13800000001', 'admin@minishop.cn', '/images/avatars/admin.jpg', 1, 0.00, 0, DATE_SUB(NOW(), INTERVAL 15 DAY), NOW(), 0),
(2, 'seller1', '$2a$10$nmad9Rz1UMBzPLcndUFvyeU8WRNlxE5sCs1qZAXSSXpB89JNJDyv2', '智选数码掌柜', 'SELLER', '13800000002', 'seller1@minishop.cn', '/images/avatars/seller1.jpg', 1, 56800.00, 0, DATE_SUB(NOW(), INTERVAL 12 DAY), NOW(), 0),
(3, 'seller2', '$2a$10$nmad9Rz1UMBzPLcndUFvyeU8WRNlxE5sCs1qZAXSSXpB89JNJDyv2', '栖居生活馆长', 'SELLER', '13800000003', 'seller2@minishop.cn', '/images/avatars/seller2.jpg', 1, 32400.00, 0, DATE_SUB(NOW(), INTERVAL 10 DAY), NOW(), 0),
(4, 'buyer1', '$2a$10$nmad9Rz1UMBzPLcndUFvyeU8WRNlxE5sCs1qZAXSSXpB89JNJDyv2', '张小凡', 'BUYER', '13912345678', 'buyer1@minishop.cn', '/images/avatars/buyer1.jpg', 1, 18800.00, 1280, DATE_SUB(NOW(), INTERVAL 8 DAY), NOW(), 0),
(5, 'buyer2', '$2a$10$nmad9Rz1UMBzPLcndUFvyeU8WRNlxE5sCs1qZAXSSXpB89JNJDyv2', '林清浅', 'BUYER', '13987654321', 'buyer2@minishop.cn', '/images/avatars/buyer2.jpg', 1, 9600.00, 640, DATE_SUB(NOW(), INTERVAL 5 DAY), NOW(), 0),
(6, 'seller3', '$2a$10$nmad9Rz1UMBzPLcndUFvyeU8WRNlxE5sCs1qZAXSSXpB89JNJDyv2', '野趣户外主理人', 'SELLER', '13800000006', 'seller3@minishop.cn', '/images/avatars/seller2.jpg', 1, 0.00, 0, DATE_SUB(NOW(), INTERVAL 1 DAY), NOW(), 0);

-- 2. 初始化店铺（2家已过审营业，1家待审核）
INSERT INTO `shop` (`id`, `owner_user_id`, `shop_name`, `logo`, `description`, `contact_phone`, `province`, `city`, `address`, `self_operated`, `audit_status`, `status`, `description_score`, `service_score`, `delivery_score`, `create_time`, `update_time`, `deleted`) VALUES
(1, 2, 'MiniShop 智选数码旗舰店', '/images/shops/digital-shop.jpg', '官方自营数码电器旗舰店，专注旗舰手机、轻薄笔电与声学穿戴，顺丰次日达。', '400-800-1001', '广东省', '深圳市', '南山区科技园高新南一道88号', 1, 'APPROVED', 1, 4.9, 5.0, 4.9, DATE_SUB(NOW(), INTERVAL 12 DAY), NOW(), 0),
(2, 3, '栖居轻奢家居生活馆', '/images/shops/home-shop.jpg', '精选人体工学家具、质感小家电与北欧极简照明，打造理想居家空间。', '400-800-2002', '浙江省', '杭州市', '滨江区网商路699号设计中心', 0, 'APPROVED', 1, 4.8, 4.9, 4.8, DATE_SUB(NOW(), INTERVAL 10 DAY), NOW(), 0),
(3, 6, '野趣山系户外装备店', '/images/shops/outdoor-shop.jpg', '轻量化露营、徒步鞋服与专业冲锋衣，让每一次出发更自在。', '400-800-3003', '四川省', '成都市', '高新区天府软件园E区', 0, 'PENDING', 1, 4.9, 4.9, 4.9, DATE_SUB(NOW(), INTERVAL 1 DAY), NOW(), 0);

-- 3. 初始化商品分类（一级分类 + 二级分类）
INSERT INTO `category` (`id`, `parent_id`, `name`, `icon`, `sort_order`, `status`, `deleted`) VALUES
(1, 0, '手机数码', 'mobile', 1, 1, 0),
(2, 0, '电脑办公', 'laptop', 2, 1, 0),
(3, 0, '影音穿戴', 'sound', 3, 1, 0),
(4, 0, '品质家电', 'control-platform', 4, 1, 0),
(5, 0, '家具灯饰', 'home', 5, 1, 0),
(6, 0, '运动户外', 'flag', 6, 1, 0),
(11, 1, '旗舰手机', 'mobile', 1, 1, 0),
(12, 1, '平板电脑', 'tablet', 2, 1, 0),
(21, 2, '轻薄笔记本', 'laptop', 1, 1, 0),
(22, 2, '机械键盘', 'keyboard', 2, 1, 0),
(31, 3, '降噪耳机', 'sound', 1, 1, 0),
(32, 3, '智能手表', 'time', 2, 1, 0),
(41, 4, '咖啡饮水', 'shop', 1, 1, 0),
(42, 4, '个护清洁', 'star', 2, 1, 0),
(51, 5, '人体工学椅', 'home', 1, 1, 0),
(52, 5, '护眼台灯', 'lightbulb', 2, 1, 0),
(61, 6, '缓震跑鞋', 'flag', 1, 1, 0),
(62, 6, '露营装备', 'map', 2, 1, 0);

-- 4. 初始化品牌
INSERT INTO `brand` (`id`, `name`, `logo`, `description`, `sort_order`, `status`, `deleted`) VALUES
(1, '星耀 NovaTech', '/images/brands/novatech.jpg', '旗舰智能终端与影像科技品牌', 1, 1, 0),
(2, '极光 AeroBook', '/images/brands/aerobook.jpg', '超轻薄高性能移动办公设备', 2, 1, 0),
(3, '声境 AcousticLab', '/images/brands/acoustic.jpg', 'Hi-Res 无损声学与主动降噪专家', 3, 1, 0),
(4, '键悦 KeyCraft', '/images/brands/keycraft.jpg', '客制化铝坨坨机械键盘与外设', 4, 1, 0),
(5, '醇境 BrewMaster', '/images/brands/brewmaster.jpg', '意式家用精品咖啡机品牌', 5, 1, 0),
(6, '舒脊 ErgoLife', '/images/brands/ergolife.jpg', '专注久坐护腰人体工学家具', 6, 1, 0),
(7, '微光 LumiNord', '/images/brands/luminord.jpg', '全光谱护眼桌面照明美学', 7, 1, 0),
(8, '疾风 StrideX', '/images/brands/stridex.jpg', '碳板竞速与日常缓震运动装备', 8, 1, 0);

-- 5. 初始化商品 SPU（10件已过审上架 + 1件待审核供管理员审核体验）
INSERT INTO `goods` (`id`, `shop_id`, `category_id`, `brand_id`, `name`, `subtitle`, `main_image`, `gallery_images`, `detail_html`, `price`, `original_price`, `stock`, `sales_count`, `market_enable`, `audit_status`, `is_hot`, `is_new`, `create_time`, `update_time`, `deleted`) VALUES
(1, 1, 11, 1, '星耀 Nova X15 Pro 5G 旗舰影像手机', '骁龙旗舰芯 | 1英寸可变光圈主摄 | 120W疾速闪充 | 2K LTPO微曲屏', '/images/products/phone.jpg', '["/images/products/phone.jpg","/images/products/phone-2.jpg"]', '<div class="goods-rich-detail"><h3>旗舰光学，随手大片</h3><p>搭载全新一代旗舰移动平台与联合调校三摄系统，支持全焦段8K视频录制与IP68级防尘抗水。</p><ul><li>6.78英寸 1-120Hz 自适应刷新率护眼直屏</li><li>5500mAh 超大硅碳电池 + 120W 有线 / 50W 无线快充</li><li>航天级钛金属中框，手感温润轻盈</li></ul></div>', 4999.00, 5499.00, 120, 486, 1, 'APPROVED', 1, 1, DATE_SUB(NOW(), INTERVAL 10 DAY), NOW(), 0),
(2, 1, 21, 2, '极光 AeroBook 14 OLED 轻薄全能本', '1.18kg 镁铝合金机身 | 2.8K 120Hz OLED | 32GB 大内存 | 18小时续航', '/images/products/laptop.jpg', '["/images/products/laptop.jpg","/images/products/laptop-2.jpg"]', '<div class="goods-rich-detail"><h3>轻盈随行，满血创作</h3><p>CNC 一体成型机身搭配 100% DCI-P3 广色域 OLED 屏幕，轻松胜任代码开发、剪辑与多任务办公。</p><ul><li>双雷电4全功能接口 + HDMI 2.1</li><li>静谧双风扇散热架构，高负载依然冷静</li></ul></div>', 6299.00, 6999.00, 65, 312, 1, 'APPROVED', 1, 1, DATE_SUB(NOW(), INTERVAL 9 DAY), NOW(), 0),
(3, 1, 31, 3, '声境 AirPulse Pro 旗舰主动降噪头戴耳机', '48dB 深度自适应降噪 | 空间音频 | LDAC 无损传输 | 60小时长续航', '/images/products/headphone.jpg', '["/images/products/headphone.jpg"]', '<div class="goods-rich-detail"><h3>静谧声场，沉浸聆听</h3><p>40mm 定制镀钛动圈单元，结合六麦克风波束成形通话降噪，无论通勤还是办公皆可一键进入专属静界。</p></div>', 1299.00, 1599.00, 180, 645, 1, 'APPROVED', 1, 0, DATE_SUB(NOW(), INTERVAL 9 DAY), NOW(), 0),
(4, 1, 32, 1, '星耀 Watch Ultra 蓝宝石智能运动手表', '双频五星精准定位 | 心率血氧全天监测 | 14天超长续航 | 100米防水', '/images/products/watch.jpg', '["/images/products/watch.jpg"]', '<div class="goods-rich-detail"><h3>全天候健康与运动管家</h3><p>高强度钛合金表壳配蓝宝石玻璃镜面，内置 120+ 专业运动模式与 NFC 门禁公交卡。</p></div>', 1699.00, 1999.00, 95, 278, 1, 'APPROVED', 1, 1, DATE_SUB(NOW(), INTERVAL 8 DAY), NOW(), 0),
(5, 1, 22, 4, '键悦 KeyCraft K75 铝坨坨三模客制化机械键盘', '全铝CNC机身 | Gasket 软弹结构 | 蓝牙/2.4G/有线三模 | 全键热插拔', '/images/products/keyboard.jpg', '["/images/products/keyboard.jpg"]', '<div class="goods-rich-detail"><h3>指尖韵律，麻将音天花板</h3><p>五层消音填充搭配原厂 PBT 双色键帽，8000mAh 超大电池告别电量焦虑。</p></div>', 599.00, 699.00, 210, 820, 1, 'APPROVED', 1, 0, DATE_SUB(NOW(), INTERVAL 8 DAY), NOW(), 0),
(6, 2, 41, 5, '醇境 Barista Mini 意式半自动研磨咖啡机', '20Bar 黄金萃取 | 精准PID控温 | 强劲蒸汽奶泡 | 不锈钢拉丝机身', '/images/products/coffee.jpg', '["/images/products/coffee.jpg"]', '<div class="goods-rich-detail"><h3>把精品咖啡馆搬回家</h3><p>可视化压力表实时反馈萃取状态，30秒快速预热，每日清晨轻松制作浓郁拉花拿铁。</p></div>', 1899.00, 2299.00, 72, 234, 1, 'APPROVED', 1, 1, DATE_SUB(NOW(), INTERVAL 7 DAY), NOW(), 0),
(7, 2, 51, 6, '舒脊 ErgoPro 追背护腰人体工学电脑椅', '自适应动态双背 | 4D联动扶手 | 135°大角度后仰带脚踏 | 进口透气网布', '/images/products/chair.jpg', '["/images/products/chair.jpg"]', '<div class="goods-rich-detail"><h3>久坐不累，贴合每一寸脊柱曲线</h3><p>通过 BIFMA 国际安全认证与四级防爆气压棒，专为程序员与居家办公人士打造。</p></div>', 1499.00, 1899.00, 88, 391, 1, 'APPROVED', 1, 0, DATE_SUB(NOW(), INTERVAL 7 DAY), NOW(), 0),
(8, 2, 52, 7, '微光 LumiDesk Pro 国AA级全光谱护眼台灯', 'Ra98高显色 | 无蓝光频闪 | 智能入座感应调光 | 极简铝合金灯臂', '/images/products/lamp.jpg', '["/images/products/lamp.jpg"]', '<div class="goods-rich-detail"><h3>自然阳光般的桌面光线</h3><p>双翼广角柔光透镜，照亮1.8米宽阔桌面，无级旋钮自由调节色温与亮度。</p></div>', 369.00, 459.00, 260, 510, 1, 'APPROVED', 0, 1, DATE_SUB(NOW(), INTERVAL 6 DAY), NOW(), 0),
(9, 1, 12, 1, '星耀 Pad Air 11.5英寸 柔光护眼平板', '2.5K 144Hz 柔光屏 | 八扬声器全景声 | 支持磁吸手写笔与键盘套装', '/images/products/tablet.jpg', '["/images/products/tablet.jpg"]', '<div class="goods-rich-detail"><h3>纸感书写，娱乐办公两相宜</h3><p>纳米蚀刻防眩光屏幕有效减少97%环境反光，超薄金属一体化机身仅重490g。</p></div>', 2199.00, 2499.00, 110, 196, 1, 'APPROVED', 0, 1, DATE_SUB(NOW(), INTERVAL 5 DAY), NOW(), 0),
(10, 2, 61, 8, '疾风 CloudRun 3.0 超临界氮气缓震跑鞋', '全掌超临界发泡中底 | 透气贾卡飞织鞋面 | 止滑耐磨橡胶大底', '/images/products/shoes.jpg', '["/images/products/shoes.jpg"]', '<div class="goods-rich-detail"><h3>轻弹推进，畅跑十公里</h3><p>42码单只仅重228g，兼具日常慢跑舒适脚感与速度训练回弹支撑。</p></div>', 459.00, 599.00, 300, 428, 1, 'APPROVED', 1, 0, DATE_SUB(NOW(), INTERVAL 4 DAY), NOW(), 0),
(11, 2, 42, 5, '醇境 SonicClean Pro 高速负离子吹风机（待审核新品）', '11万转高速无刷马达 | 2亿等离子柔顺护发 | 58°C智能恒温', '/images/products/dryer.jpg', '["/images/products/dryer.jpg"]', '<div class="goods-rich-detail"><h3>3分钟速干，抚平毛躁</h3><p>静音风道设计，磁吸顺滑风嘴一键切换。</p></div>', 499.00, 599.00, 80, 0, 1, 'PENDING', 0, 1, DATE_SUB(NOW(), INTERVAL 1 DAY), NOW(), 0);

-- 6. 初始化商品 SKU
INSERT INTO `goods_sku` (`id`, `goods_id`, `sku_code`, `spec_text`, `spec_json`, `image`, `price`, `original_price`, `stock`, `deleted`) VALUES
(1, 1, 'NOVA15-TIT-256', '原色钛金属 / 12GB+256GB', '{"颜色":"原色钛金属","版本":"12GB+256GB"}', '/images/products/phone.jpg', 4999.00, 5499.00, 50, 0),
(2, 1, 'NOVA15-TIT-512', '原色钛金属 / 16GB+512GB', '{"颜色":"原色钛金属","版本":"16GB+512GB"}', '/images/products/phone.jpg', 5499.00, 5999.00, 40, 0),
(3, 1, 'NOVA15-BLK-512', '曜石黑 / 16GB+512GB', '{"颜色":"曜石黑","版本":"16GB+512GB"}', '/images/products/phone-2.jpg', 5499.00, 5999.00, 30, 0),
(4, 2, 'AERO14-SLV-1T', '星光银 / 32GB+1TB OLED', '{"颜色":"星光银","配置":"32GB+1TB"}', '/images/products/laptop.jpg', 6299.00, 6999.00, 35, 0),
(5, 2, 'AERO14-GRY-2T', '深空灰 / 32GB+2TB OLED', '{"颜色":"深空灰","配置":"32GB+2TB"}', '/images/products/laptop-2.jpg', 6899.00, 7599.00, 30, 0),
(6, 3, 'PULSE-WHT', '月光白 / 标准版', '{"颜色":"月光白"}', '/images/products/headphone.jpg', 1299.00, 1599.00, 100, 0),
(7, 3, 'PULSE-BLK', '午夜黑 / 标准版', '{"颜色":"午夜黑"}', '/images/products/headphone.jpg', 1299.00, 1599.00, 80, 0),
(8, 4, 'WATCH-46-FLU', '钛金灰 / 氟橡胶表带', '{"表带":"氟橡胶表带"}', '/images/products/watch.jpg', 1699.00, 1999.00, 55, 0),
(9, 4, 'WATCH-46-TIT', '钛金灰 / 钛金属表带', '{"表带":"钛金属表带"}', '/images/products/watch.jpg', 1999.00, 2299.00, 40, 0),
(10, 5, 'K75-WHT-LIN', '阳极银白 / 冰淇淋线性轴', '{"配色":"阳极银白","轴体":"线性轴"}', '/images/products/keyboard.jpg', 599.00, 699.00, 120, 0),
(11, 5, 'K75-OBS-TAC', '曜夜黑 / 段落提前轴', '{"配色":"曜夜黑","轴体":"段落轴"}', '/images/products/keyboard.jpg', 629.00, 729.00, 90, 0),
(12, 6, 'BREW-STD', '拉丝银 / 标准单机版', '{"版本":"标准单机版"}', '/images/products/coffee.jpg', 1899.00, 2299.00, 42, 0),
(13, 6, 'BREW-PRO', '拉丝银 / 含磨豆机大师套装', '{"版本":"大师套装"}', '/images/products/coffee.jpg', 2399.00, 2799.00, 30, 0),
(14, 7, 'ERGO-GRY-NO', '星云灰 / 无脚踏版', '{"配色":"星云灰","配置":"无脚踏"}', '/images/products/chair.jpg', 1499.00, 1899.00, 48, 0),
(15, 7, 'ERGO-GRY-FT', '星云灰 / 尊享带脚踏版', '{"配色":"星云灰","配置":"带脚踏"}', '/images/products/chair.jpg', 1699.00, 2099.00, 40, 0),
(16, 8, 'LUMI-SLV', '极简银 / 底座款', '{"颜色":"极简银","安装":"底座款"}', '/images/products/lamp.jpg', 369.00, 459.00, 160, 0),
(17, 8, 'LUMI-CLAMP', '极简银 / 桌夹款', '{"颜色":"极简银","安装":"桌夹款"}', '/images/products/lamp.jpg', 389.00, 479.00, 100, 0),
(18, 9, 'PAD-8-256', '苍岭绿 / 8GB+256GB', '{"颜色":"苍岭绿","容量":"256GB"}', '/images/products/tablet.jpg', 2199.00, 2499.00, 60, 0),
(19, 9, 'PAD-12-512', '星河灰 / 12GB+512GB 套装', '{"颜色":"星河灰","容量":"512GB+手写笔"}', '/images/products/tablet.jpg', 2699.00, 2999.00, 50, 0),
(20, 10, 'SHOE-WHT-41', '云雾白 / 41码', '{"颜色":"云雾白","尺码":"41"}', '/images/products/shoes.jpg', 459.00, 599.00, 150, 0),
(21, 10, 'SHOE-RED-42', '竞速红 / 42码', '{"颜色":"竞速红","尺码":"42"}', '/images/products/shoes.jpg', 459.00, 599.00, 150, 0),
(22, 11, 'DRYER-PRL', '珍珠白 / 标准版', '{"颜色":"珍珠白"}', '/images/products/dryer.jpg', 499.00, 599.00, 80, 0);

-- 7. 初始化买家默认地址
INSERT INTO `user_address` (`id`, `user_id`, `receiver_name`, `receiver_phone`, `province`, `city`, `district`, `detail_address`, `tag`, `is_default`, `deleted`) VALUES
(1, 4, '张小凡', '13912345678', '上海市', '上海市', '浦东新区', '张江高科技园区博云路2号A座1208室', '公司', 1, 0),
(2, 4, '张小凡', '13912345678', '上海市', '上海市', '徐汇区', '漕溪北路398号汇智大厦902室', '家', 0, 0),
(3, 5, '林清浅', '13987654321', '北京市', '北京市', '海淀区', '中关村南大街5号科研楼3层', '公司', 1, 0);

-- 8. 初始化优惠券模板（平台通用券 + 店铺专属券）
INSERT INTO `coupon` (`id`, `shop_id`, `title`, `discount_amount`, `min_spend`, `total_count`, `received_count`, `start_time`, `end_time`, `status`, `deleted`) VALUES
(1, 0, '平台新人满500减50通用券', 50.00, 500.00, 500, 68, DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_ADD(NOW(), INTERVAL 60 DAY), 1, 0),
(2, 0, '全品类大促满2000减200神券', 200.00, 2000.00, 300, 42, DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_ADD(NOW(), INTERVAL 60 DAY), 1, 0),
(3, 1, '智选数码满1000减120专享券', 120.00, 1000.00, 200, 35, DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_ADD(NOW(), INTERVAL 45 DAY), 1, 0),
(4, 2, '栖居生活馆满300减40焕新券', 40.00, 300.00, 200, 29, DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_ADD(NOW(), INTERVAL 45 DAY), 1, 0);

-- 预发放给 buyer1 两张未使用优惠券
INSERT INTO `user_coupon` (`id`, `user_id`, `coupon_id`, `shop_id`, `title`, `discount_amount`, `min_spend`, `status`, `end_time`, `deleted`) VALUES
(1, 4, 1, 0, '平台新人满500减50通用券', 50.00, 500.00, 'UNUSED', DATE_ADD(NOW(), INTERVAL 60 DAY), 0),
(2, 4, 3, 1, '智选数码满1000减120专享券', 120.00, 1000.00, 'UNUSED', DATE_ADD(NOW(), INTERVAL 45 DAY), 0);

-- 9. 初始化秒杀场次与秒杀商品
INSERT INTO `seckill_activity` (`id`, `title`, `time_slot`, `start_time`, `end_time`, `status`, `deleted`) VALUES
(1, '今日超级秒杀 · 爆款直降', '10:00 场', DATE_SUB(NOW(), INTERVAL 2 HOUR), DATE_ADD(NOW(), INTERVAL 22 HOUR), 1, 0),
(2, '晚间宠粉专场 · 限时限量', '20:00 场', DATE_ADD(NOW(), INTERVAL 6 HOUR), DATE_ADD(NOW(), INTERVAL 30 HOUR), 1, 0);

INSERT INTO `seckill_goods` (`id`, `activity_id`, `goods_id`, `sku_id`, `shop_id`, `seckill_price`, `seckill_stock`, `sold_count`, `audit_status`, `deleted`) VALUES
(1, 1, 3, 6, 1, 999.00, 50, 32, 'APPROVED', 0),
(2, 1, 5, 10, 1, 479.00, 80, 59, 'APPROVED', 0),
(3, 1, 8, 16, 2, 289.00, 60, 41, 'APPROVED', 0),
(4, 1, 10, 20, 2, 359.00, 100, 74, 'APPROVED', 0),
(5, 1, 4, 8, 1, 1399.00, 40, 21, 'APPROVED', 0),
(6, 2, 6, 12, 2, 1599.00, 30, 8, 'APPROVED', 0);

-- 10. 初始化首页轮播图与楼层配置
INSERT INTO `home_banner` (`id`, `title`, `subtitle`, `image_url`, `link_url`, `position`, `bg_color`, `sort_order`, `status`, `deleted`) VALUES
(1, '星耀 Nova X15 Pro 旗舰首发', '1英寸可变光圈主摄 · 领券最高直降200元 · 享12期免息', '/images/banners/banner-phone.jpg', '/goods/1', 'HERO_BANNER', '#181c2c', 1, 1, 0),
(2, '极光 AeroBook 14 OLED 轻薄焕新', '1.18kg 超轻镁合金机身 · 2.8K 高刷原色屏 · 限时赠内胆包', '/images/banners/banner-laptop.jpg', '/goods/2', 'HERO_BANNER', '#0f2942', 2, 1, 0),
(3, '栖居理想生活 · 家居焕新季', '人体工学椅 / 意式咖啡机 / 全光谱台灯 满300减40', '/images/banners/banner-home.jpg', '/goods?categoryId=5', 'HERO_BANNER', '#3d241c', 3, 1, 0),
(4, '限时超级秒杀 每日10点开抢', '声学降噪耳机、客制化键盘低至6折起', '/images/banners/banner-seckill.jpg', '/seckill', 'PROMO_CARD', '#c81d25', 4, 1, 0);

-- 11. 初始化历史订单与订单明细（跨近7天，让平台/商家数据看板直接呈现真实统计图表）
INSERT INTO `trade_order` (`id`, `order_sn`, `user_id`, `shop_id`, `shop_name`, `total_amount`, `discount_amount`, `freight_amount`, `pay_amount`, `pay_method`, `order_status`, `receiver_name`, `receiver_phone`, `receiver_address`, `buyer_remark`, `logistics_company`, `tracking_no`, `pay_time`, `ship_time`, `receive_time`, `create_time`, `update_time`, `deleted`) VALUES
(1, 'MS202612010001', 4, 1, 'MiniShop 智选数码旗舰店', 4999.00, 200.00, 0.00, 4799.00, 'ALIPAY', 'COMPLETED', '张小凡', '13912345678', '上海市上海市浦东新区张江高科技园区博云路2号A座1208室', '请顺丰加急发货', '顺丰速运', 'SF1029384756', DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY), NOW(), 0),
(2, 'MS202612030002', 5, 2, '栖居轻奢家居生活馆', 1899.00, 40.00, 0.00, 1859.00, 'WECHAT', 'COMPLETED', '林清浅', '13987654321', '北京市北京市海淀区中关村南大街5号科研楼3层', '周末送货', '京东物流', 'JD8827364512', DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY), NOW(), 0),
(3, 'MS202612050003', 4, 1, 'MiniShop 智选数码旗舰店', 1898.00, 50.00, 0.00, 1848.00, 'BALANCE', 'WAIT_RECEIVE', '张小凡', '13912345678', '上海市上海市浦东新区张江高科技园区博云路2号A座1208室', '', '顺丰速运', 'SF9918273645', DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), NULL, DATE_SUB(NOW(), INTERVAL 2 DAY), NOW(), 0),
(4, 'MS202612060004', 5, 1, 'MiniShop 智选数码旗舰店', 6299.00, 200.00, 0.00, 6099.00, 'ALIPAY', 'WAIT_SHIP', '林清浅', '13987654321', '北京市北京市海淀区中关村南大街5号科研楼3层', '需要电子发票', NULL, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY), NULL, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY), NOW(), 0),
(5, 'MS202612060005', 4, 2, '栖居轻奢家居生活馆', 1499.00, 0.00, 0.00, 1499.00, 'WECHAT', 'AFTER_SALE', '张小凡', '13912345678', '上海市上海市浦东新区张江高科技园区博云路2号A座1208室', '', '德邦快递', 'DP5526172839', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), NULL, DATE_SUB(NOW(), INTERVAL 3 DAY), NOW(), 0),
(6, 'MS202612070006', 4, 2, '栖居轻奢家居生活馆', 828.00, 0.00, 0.00, 828.00, NULL, 'WAIT_PAY', '张小凡', '13912345678', '上海市上海市浦东新区张江高科技园区博云路2号A座1208室', '尽快安排', NULL, NULL, NULL, NULL, NULL, NOW(), NOW(), 0);

INSERT INTO `order_item` (`id`, `order_id`, `order_sn`, `goods_id`, `sku_id`, `goods_name`, `goods_image`, `spec_text`, `unit_price`, `quantity`, `subtotal_amount`, `commented`, `deleted`) VALUES
(1, 1, 'MS202612010001', 1, 1, '星耀 Nova X15 Pro 5G 旗舰影像手机', '/images/products/phone.jpg', '原色钛金属 / 12GB+256GB', 4999.00, 1, 4999.00, 1, 0),
(2, 2, 'MS202612030002', 6, 12, '醇境 Barista Mini 意式半自动研磨咖啡机', '/images/products/coffee.jpg', '拉丝银 / 标准单机版', 1899.00, 1, 1899.00, 1, 0),
(3, 3, 'MS202612050003', 3, 6, '声境 AirPulse Pro 旗舰主动降噪头戴耳机', '/images/products/headphone.jpg', '月光白 / 标准版', 1299.00, 1, 1299.00, 0, 0),
(4, 3, 'MS202612050003', 5, 10, '键悦 KeyCraft K75 铝坨坨三模客制化机械键盘', '/images/products/keyboard.jpg', '阳极银白 / 冰淇淋线性轴', 599.00, 1, 599.00, 0, 0),
(5, 4, 'MS202612060004', 2, 4, '极光 AeroBook 14 OLED 轻薄全能本', '/images/products/laptop.jpg', '星光银 / 32GB+1TB OLED', 6299.00, 1, 6299.00, 0, 0),
(6, 5, 'MS202612060005', 7, 14, '舒脊 ErgoPro 追背护腰人体工学电脑椅', '/images/products/chair.jpg', '星云灰 / 无脚踏版', 1499.00, 1, 1499.00, 0, 0),
(7, 6, 'MS202612070006', 8, 16, '微光 LumiDesk Pro 国AA级全光谱护眼台灯', '/images/products/lamp.jpg', '极简银 / 底座款', 369.00, 1, 369.00, 0, 0),
(8, 6, 'MS202612070006', 10, 20, '疾风 CloudRun 3.0 超临界氮气缓震跑鞋', '/images/products/shoes.jpg', '云雾白 / 41码', 459.00, 1, 459.00, 0, 0);

-- 12. 初始化售后单（1条待处理供商家审核）
INSERT INTO `after_sale` (`id`, `service_sn`, `order_id`, `order_sn`, `user_id`, `shop_id`, `service_type`, `refund_amount`, `reason`, `description`, `status`, `origin_order_status`, `create_time`, `update_time`, `deleted`) VALUES
(1, 'AS202612060001', 5, 'MS202612060005', 4, 2, 'RETURN_REFUND', 1499.00, '尺寸与书桌高度不匹配', '想更换为带脚踏升级款，外包装完好未拆封。', 'PENDING', 'WAIT_RECEIVE', DATE_SUB(NOW(), INTERVAL 1 DAY), NOW(), 0);

-- 13. 初始化商品评价
INSERT INTO `goods_comment` (`id`, `order_id`, `order_item_id`, `goods_id`, `shop_id`, `user_id`, `user_nickname`, `user_avatar`, `spec_text`, `rating`, `content`, `reply_content`, `reply_time`, `create_time`, `deleted`) VALUES
(1, 1, 1, 1, 1, 4, '张小凡', '/images/avatars/buyer1.jpg', '原色钛金属 / 12GB+256GB', 5, '钛金属手感太惊艳了！夜景拍照层次感很强，充电二十多分钟就满了，顺丰次日达包装非常严实。', '感谢您对智选数码的信任，祝您使用愉快！', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY), 0),
(2, 2, 2, 6, 2, 5, '林清浅', '/images/avatars/buyer2.jpg', '拉丝银 / 标准单机版', 5, '萃取出的油脂非常绵密，蒸汽打奶泡也很有劲，放在餐边柜颜值拉满，每天早上来一杯拿铁幸福感爆棚！', '谢谢认可，有任何萃取参数问题随时联系我们~', DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), 0),
(3, 1, 1, 3, 1, 5, '林清浅', '/images/avatars/buyer2.jpg', '月光白 / 标准版', 5, '降噪一开地铁瞬间安静，耳罩蛋白皮非常柔软不夹头，续航一周充一次电完全够用。', NULL, NULL, DATE_SUB(NOW(), INTERVAL 3 DAY), 0),
(4, 1, 1, 5, 1, 4, '张小凡', '/images/avatars/buyer1.jpg', '阳极银白 / 冰淇淋线性轴', 5, '全铝机身质感扎实，敲代码声音特别干净清脆，三模切换 Mac 和 Windows 很流畅。', NULL, NULL, DATE_SUB(NOW(), INTERVAL 2 DAY), 0);

-- 14. 初始化默认收藏与购物车示例
INSERT INTO `user_favorite` (`id`, `user_id`, `goods_id`, `deleted`) VALUES
(1, 4, 1, 0),
(2, 4, 3, 0),
(3, 4, 6, 0);

INSERT INTO `cart_item` (`id`, `user_id`, `shop_id`, `goods_id`, `sku_id`, `quantity`, `checked`, `deleted`) VALUES
(1, 4, 1, 5, 10, 1, 1, 0),
(2, 4, 2, 8, 16, 1, 1, 0);
