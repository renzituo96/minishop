package com.minishop;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.minishop.common.exception.BusinessException;
import com.minishop.common.result.ResultCode;
import com.minishop.common.security.HtmlSanitizer;
import com.minishop.common.security.LoginAttemptGuard;
import com.minishop.common.security.RateLimitInterceptor;
import com.minishop.common.security.UserContext;
import com.minishop.dto.AiChatDTO;
import com.minishop.dto.OrderCreateDTO;
import com.minishop.entity.*;
import com.minishop.mapper.*;
import com.minishop.service.MarketingService;
import com.minishop.service.OrderService;
import com.minishop.service.impl.AiChatServiceImpl;
import com.minishop.vo.AiChatVO;
import com.minishop.vo.OrderVO;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "minishop.ai.api-url=",
        "minishop.ai.api-key=",
        "minishop.ai.model="
})
@AutoConfigureMockMvc
class MiniShopDefectRegressionTests {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private OrderService orderService;
    @Autowired
    private MarketingService marketingService;
    @Autowired
    private RateLimitInterceptor rateLimitInterceptor;
    @Autowired
    private LoginAttemptGuard loginAttemptGuard;

    @AfterEach
    void resetGuards() {
        rateLimitInterceptor.reset();
        loginAttemptGuard.reset();
        UserContext.clear();
    }
    @Autowired
    private GoodsMapper goodsMapper;
    @Autowired
    private GoodsSkuMapper goodsSkuMapper;
    @Autowired
    private TradeOrderMapper tradeOrderMapper;
    @Autowired
    private OrderItemMapper orderItemMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private UserCouponMapper userCouponMapper;
    @Autowired
    private CouponMapper couponMapper;
    @Autowired
    private SeckillGoodsMapper seckillGoodsMapper;
    @Autowired
    private SeckillActivityMapper seckillActivityMapper;
    @Autowired
    private UserAddressMapper userAddressMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Value("${minishop.upload.dir:./uploads}")
    private String uploadDir;

    private String login(String username, String password, String expectedRole) throws Exception {
        String body = String.format("{\"username\":\"%s\",\"password\":\"%s\",\"expectedRole\":\"%s\"}",
                username, password, expectedRole);
        String resp = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(resp).path("data").path("token").asText();
    }

    /**
     * H-01: 并发下单防超卖与库存/销量一致性验证
     */
    @Test
    void testH01ConcurrentOrdersPreventOverselling() throws Exception {
        LocalDateTime now = LocalDateTime.now();
        Goods goods = new Goods();
        goods.setShopId(1L);
        goods.setCategoryId(11L);
        goods.setBrandId(1L);
        goods.setName("并发防超卖测试商品-" + UUID.randomUUID().toString().substring(0, 6));
        goods.setMainImage("/images/products/phone.jpg");
        goods.setPrice(new BigDecimal("100.00"));
        goods.setOriginalPrice(new BigDecimal("120.00"));
        goods.setStock(1);
        goods.setSalesCount(0);
        goods.setMarketEnable(1);
        goods.setAuditStatus("APPROVED");
        goods.setIsHot(0);
        goods.setIsNew(1);
        goods.setCreateTime(now);
        goods.setUpdateTime(now);
        goods.setDeleted(0);
        goodsMapper.insert(goods);

        GoodsSku sku = new GoodsSku();
        sku.setGoodsId(goods.getId());
        sku.setSkuCode("CONC-" + goods.getId());
        sku.setSpecText("限量1件");
        sku.setPrice(new BigDecimal("100.00"));
        sku.setOriginalPrice(new BigDecimal("120.00"));
        sku.setStock(1);
        sku.setCreateTime(now);
        sku.setUpdateTime(now);
        sku.setDeleted(0);
        goodsSkuMapper.insert(sku);

        List<Long> createdOrderIds = Collections.synchronizedList(new ArrayList<>());
        ExecutorService pool = Executors.newFixedThreadPool(12);
        try {
            int threads = 12;
            CountDownLatch ready = new CountDownLatch(threads);
            CountDownLatch start = new CountDownLatch(1);
            AtomicInteger successCount = new AtomicInteger(0);
            AtomicInteger stockFailureCount = new AtomicInteger(0);
            List<Future<?>> futures = new ArrayList<>();

            for (int i = 0; i < threads; i++) {
                final Long buyerId = (i % 2 == 0) ? 4L : 5L;
                final Long addressId = (i % 2 == 0) ? 1L : 3L;
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    try {
                        start.await();
                        OrderCreateDTO dto = new OrderCreateDTO();
                        dto.setAddressId(addressId);
                        dto.setDirectSkuId(sku.getId());
                        dto.setDirectQuantity(1);
                        List<OrderVO> orders = orderService.create(buyerId, dto);
                        successCount.incrementAndGet();
                        orders.forEach(o -> createdOrderIds.add(o.getId()));
                    } catch (BusinessException be) {
                        if (be.getCode() == ResultCode.STOCK_NOT_ENOUGH.getCode()) {
                            stockFailureCount.incrementAndGet();
                        } else {
                            throw be;
                        }
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                    }
                }));
            }

            ready.await();
            start.countDown();
            for (Future<?> f : futures) {
                f.get();
            }

            assertEquals(1, successCount.get(), "库存为1时并发下单只能成功1单");
            assertEquals(11, stockFailureCount.get(), "其余11路请求必须因库存不足失败");

            GoodsSku afterSku = goodsSkuMapper.selectById(sku.getId());
            Goods afterGoods = goodsMapper.selectById(goods.getId());
            assertEquals(0, afterSku.getStock());
            assertEquals(0, afterGoods.getStock());
            assertEquals(1, afterGoods.getSalesCount());

            // 取消成功订单，校验库存与销量回滚
            Long orderId = createdOrderIds.get(0);
            orderService.cancel(1L, "ADMIN", orderId);
            assertEquals(1, goodsSkuMapper.selectById(sku.getId()).getStock());
            assertEquals(0, goodsMapper.selectById(goods.getId()).getSalesCount());
        } finally {
            pool.shutdownNow();
            for (Long oid : createdOrderIds) {
                jdbcTemplate.update("DELETE FROM order_item WHERE order_id = ?", oid);
                jdbcTemplate.update("DELETE FROM trade_order WHERE id = ?", oid);
            }
            jdbcTemplate.update("DELETE FROM goods_sku WHERE id = ?", sku.getId());
            jdbcTemplate.update("DELETE FROM goods WHERE id = ?", goods.getId());
        }
    }

    /**
     * H-02: 越权读取他人用户信息拦截（IDOR）
     */
    @Test
    void testH02UserIdorProtection() throws Exception {
        String buyerToken = login("buyer1", "123456", "BUYER");
        String adminToken = login("admin", "123456", "ADMIN");

        // buyer1(id=4) 读取 admin(id=1) / seller1(id=2) 必须返回 403
        mockMvc.perform(get("/api/users/1").header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        mockMvc.perform(get("/api/users/2").header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        // 本人可读取自己资料
        mockMvc.perform(get("/api/users/4").header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value("buyer1"));

        // 管理员可读取任意用户资料
        mockMvc.perform(get("/api/users/4").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.username").value("buyer1"));
    }

    /**
     * H-03: 用户被禁用、重新启用(旧Token版本号失效)、改密、删除后，旧 JWT 立即失效
     */
    @Test
    void testH03TokenRevocationOnDisableDeleteAndPasswordChange() throws Exception {
        String adminToken = login("admin", "123456", "ADMIN");
        String username = "reg_tmp_" + UUID.randomUUID().toString().substring(0, 8);
        Long userId = null;
        try {
            String regBody = String.format("{\"username\":\"%s\",\"password\":\"123456\",\"nickname\":\"临时测试\"}", username);
            String regResp = mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(regBody))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            JsonNode regData = objectMapper.readTree(regResp).path("data");
            String token1 = regData.path("token").asText();
            userId = regData.path("user").path("id").asLong();

            // 1. 正常状态访问受保护接口
            mockMvc.perform(get("/api/cart").header("Authorization", "Bearer " + token1))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            // 2. 管理员禁用后，旧令牌立即返回 401
            mockMvc.perform(patch("/api/users/" + userId + "/status")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":0}"))
                    .andExpect(status().isOk());

            mockMvc.perform(get("/api/cart").header("Authorization", "Bearer " + token1))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value(401));

            // 3. 管理员重新启用后，禁用前的旧令牌因 token_version 升级仍不可复用
            mockMvc.perform(patch("/api/users/" + userId + "/status")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":1}"))
                    .andExpect(status().isOk());

            mockMvc.perform(get("/api/cart").header("Authorization", "Bearer " + token1))
                    .andExpect(status().isUnauthorized());

            // 4. 重新登录拿到新令牌可正常访问，修改密码后该令牌立即失效
            String token2 = login(username, "123456", "BUYER");
            mockMvc.perform(get("/api/cart").header("Authorization", "Bearer " + token2))
                    .andExpect(status().isOk());

            mockMvc.perform(put("/api/users/profile")
                            .header("Authorization", "Bearer " + token2)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nickname\":\"临时测试改密\",\"password\":\"654321\"}"))
                    .andExpect(status().isOk());

            mockMvc.perform(get("/api/cart").header("Authorization", "Bearer " + token2))
                    .andExpect(status().isUnauthorized());

            // 5. 新密码登录后，管理员删除用户，令牌立即失效
            String token3 = login(username, "654321", "BUYER");
            mockMvc.perform(delete("/api/users/" + userId)
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk());

            mockMvc.perform(get("/api/cart").header("Authorization", "Bearer " + token3))
                    .andExpect(status().isUnauthorized());
        } finally {
            if (userId != null) {
                jdbcTemplate.update("DELETE FROM sys_user WHERE id = ?", userId);
            }
        }
    }

    /**
     * H-04: 店铺被关闭后，公共列表、商品详情、加购、下单均被拦截
     */
    @Test
    void testH04ClosedShopBlocksPublicVisibilityCartAndOrder() throws Exception {
        String adminToken = login("admin", "123456", "ADMIN");
        String buyerToken = login("buyer1", "123456", "BUYER");
        try {
            // 关闭 2 号店铺
            mockMvc.perform(patch("/api/shops/2/status")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":0}"))
                    .andExpect(status().isOk());

            // 公共商品查询该店铺返回 0 条
            mockMvc.perform(get("/api/goods").param("shopId", "2"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.total").value(0));

            // 公共商品详情拦截 (goodsId=6 属于 shop 2)
            mockMvc.perform(get("/api/goods/6"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(ResultCode.SHOP_NOT_APPROVED.getCode()));

            // 加购拦截
            mockMvc.perform(post("/api/cart")
                            .header("Authorization", "Bearer " + buyerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"goodsId\":6,\"skuId\":12,\"quantity\":1}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(ResultCode.SHOP_NOT_APPROVED.getCode()));

            // 直购下单拦截
            mockMvc.perform(post("/api/orders")
                            .header("Authorization", "Bearer " + buyerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"addressId\":1,\"directSkuId\":12,\"directQuantity\":1}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(ResultCode.SHOP_NOT_APPROVED.getCode()));
        } finally {
            // 务必恢复 2 号店铺营业
            mockMvc.perform(patch("/api/shops/2/status")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":1}"))
                    .andExpect(status().isOk());
        }
    }

    /**
     * M-01 / M-02 / O-09: 售后拒绝正确恢复 COMPLETED 状态；售后同意回滚库存、销量、优惠券、余额/积分并记录 cancel_time
     */
    @Test
    void testM01M02O09AfterSaleRejectRestoreAndApproveRollback() throws Exception {
        String buyerToken = login("buyer1", "123456", "BUYER");
        String sellerToken = login("seller1", "123456", "SELLER");

        GoodsSku beforeSku = goodsSkuMapper.selectById(1L);
        Goods beforeGoods = goodsMapper.selectById(1L);
        User beforeBuyer = userMapper.selectById(4L);

        Long orderId = null;
        Long rejectedAsId = null;
        Long approvedAsId = null;
        try {
            // 使用 buyer1 的 1 号优惠券（满500减50）直购 1 件 SKU 1（4999元）
            String createResp = mockMvc.perform(post("/api/orders")
                            .header("Authorization", "Bearer " + buyerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"addressId\":1,\"directSkuId\":1,\"directQuantity\":1,\"userCouponId\":1}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            orderId = objectMapper.readTree(createResp).path("data").get(0).path("id").asLong();

            // 余额支付 -> 商家发货 -> 买家收货 (COMPLETED)
            mockMvc.perform(post("/api/orders/pay")
                            .header("Authorization", "Bearer " + buyerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"orderIds\":[" + orderId + "],\"payMethod\":\"BALANCE\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            mockMvc.perform(patch("/api/orders/" + orderId + "/ship")
                            .header("Authorization", "Bearer " + sellerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"logisticsCompany\":\"顺丰速运\",\"trackingNo\":\"SF_TEST_001\"}"))
                    .andExpect(status().isOk());

            mockMvc.perform(patch("/api/orders/" + orderId + "/receive")
                            .header("Authorization", "Bearer " + buyerToken))
                    .andExpect(status().isOk());

            // 1. 申请售后 -> 重复申请应返回 5002（OBS-02）-> 被商家拒绝 -> 必须恢复为 COMPLETED（M-02）
            String asResp1 = mockMvc.perform(post("/api/after-sales")
                            .header("Authorization", "Bearer " + buyerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"orderId\":" + orderId + ",\"serviceType\":\"RETURN_REFUND\",\"reason\":\"测试拒绝回退\"}"))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            rejectedAsId = objectMapper.readTree(asResp1).path("data").asLong();

            mockMvc.perform(post("/api/after-sales")
                            .header("Authorization", "Bearer " + buyerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"orderId\":" + orderId + ",\"serviceType\":\"RETURN_REFUND\",\"reason\":\"重复申请\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(ResultCode.AFTER_SALE_EXISTS.getCode()));

            mockMvc.perform(patch("/api/after-sales/" + rejectedAsId + "/handle")
                            .header("Authorization", "Bearer " + sellerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"auditStatus\":\"REJECTED\",\"auditRemark\":\"资料不足\"}"))
                    .andExpect(status().isOk());

            assertEquals("COMPLETED", tradeOrderMapper.selectById(orderId).getOrderStatus(),
                    "已完成订单售后被拒绝后必须恢复为 COMPLETED");

            // 2. 再次申请售后并被商家同意退款 -> 回滚库存、销量、优惠券、余额/积分，并记录 cancel_time（M-01 & O-09）
            String asResp2 = mockMvc.perform(post("/api/after-sales")
                            .header("Authorization", "Bearer " + buyerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"orderId\":" + orderId + ",\"serviceType\":\"RETURN_REFUND\",\"reason\":\"退货退款\"}"))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            approvedAsId = objectMapper.readTree(asResp2).path("data").asLong();

            mockMvc.perform(patch("/api/after-sales/" + approvedAsId + "/handle")
                            .header("Authorization", "Bearer " + sellerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"auditStatus\":\"APPROVED\",\"auditRemark\":\"同意退款\"}"))
                    .andExpect(status().isOk());

            TradeOrder cancelledOrder = tradeOrderMapper.selectById(orderId);
            assertEquals("CANCELLED", cancelledOrder.getOrderStatus());
            assertNotNull(cancelledOrder.getCancelTime(), "售后通过后必须写入 cancel_time");

            assertEquals(beforeSku.getStock(), goodsSkuMapper.selectById(1L).getStock(), "SKU 库存必须回滚");
            assertEquals(beforeGoods.getStock(), goodsMapper.selectById(1L).getStock(), "SPU 库存必须回滚");
            assertEquals(beforeGoods.getSalesCount(), goodsMapper.selectById(1L).getSalesCount(), "SPU 销量必须回滚");

            UserCoupon restoredCoupon = userCouponMapper.selectById(1L);
            assertEquals("UNUSED", restoredCoupon.getStatus(), "优惠券必须返还为 UNUSED");
            assertNull(restoredCoupon.getUsedOrderId());

            User afterBuyer = userMapper.selectById(4L);
            assertEquals(0, beforeBuyer.getBalance().compareTo(afterBuyer.getBalance()), "余额必须全额退回");
            assertEquals(beforeBuyer.getPoints(), afterBuyer.getPoints(), "赠送积分必须同步扣回");
        } finally {
            if (rejectedAsId != null) jdbcTemplate.update("DELETE FROM after_sale WHERE id = ?", rejectedAsId);
            if (approvedAsId != null) jdbcTemplate.update("DELETE FROM after_sale WHERE id = ?", approvedAsId);
            if (orderId != null) {
                jdbcTemplate.update("DELETE FROM order_item WHERE order_id = ?", orderId);
                jdbcTemplate.update("DELETE FROM trade_order WHERE id = ?", orderId);
            }
        }
    }

    /**
     * M-03 & O-08: 秒杀活动时间窗校验 + 取消秒杀订单回滚 sold_count（动态造数，不依赖种子时间窗）
     */
    @Test
    void testM03O08SeckillTimeWindowAndCancelRollbackSoldCount() throws Exception {
        String buyerToken = login("buyer1", "123456", "BUYER");
        LocalDateTime now = LocalDateTime.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS);

        SeckillActivity futureAct = new SeckillActivity();
        futureAct.setTitle("回归测试-未来场次");
        futureAct.setTimeSlot("22:00 场");
        futureAct.setStartTime(now.plusHours(6));
        futureAct.setEndTime(now.plusHours(12));
        futureAct.setStatus(1);
        futureAct.setCreateTime(now);
        futureAct.setUpdateTime(now);
        futureAct.setDeleted(0);
        seckillActivityMapper.insert(futureAct);

        SeckillGoods futureSg = new SeckillGoods();
        futureSg.setActivityId(futureAct.getId());
        futureSg.setGoodsId(6L);
        futureSg.setSkuId(12L);
        futureSg.setShopId(2L);
        futureSg.setSeckillPrice(new BigDecimal("1599.00"));
        futureSg.setSeckillStock(20);
        futureSg.setSoldCount(0);
        futureSg.setAuditStatus("APPROVED");
        futureSg.setCreateTime(now);
        futureSg.setUpdateTime(now);
        futureSg.setDeleted(0);
        seckillGoodsMapper.insert(futureSg);

        SeckillActivity ongoingAct = new SeckillActivity();
        ongoingAct.setTitle("回归测试-进行中场次");
        ongoingAct.setTimeSlot("当前场");
        ongoingAct.setStartTime(now.minusHours(1));
        ongoingAct.setEndTime(now.plusHours(2));
        ongoingAct.setStatus(1);
        ongoingAct.setCreateTime(now);
        ongoingAct.setUpdateTime(now);
        ongoingAct.setDeleted(0);
        seckillActivityMapper.insert(ongoingAct);

        SeckillGoods ongoingSg = new SeckillGoods();
        ongoingSg.setActivityId(ongoingAct.getId());
        ongoingSg.setGoodsId(3L);
        ongoingSg.setSkuId(6L);
        ongoingSg.setShopId(1L);
        ongoingSg.setSeckillPrice(new BigDecimal("999.00"));
        ongoingSg.setSeckillStock(20);
        ongoingSg.setSoldCount(5);
        ongoingSg.setAuditStatus("APPROVED");
        ongoingSg.setCreateTime(now);
        ongoingSg.setUpdateTime(now);
        ongoingSg.setDeleted(0);
        seckillGoodsMapper.insert(ongoingSg);

        Long orderId = null;
        try {
            // O-08: 未来时间窗场次下单必须被拦截
            mockMvc.perform(post("/api/orders")
                            .header("Authorization", "Bearer " + buyerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"addressId\":1,\"directSkuId\":12,\"directQuantity\":1,\"seckillGoodsId\":" + futureSg.getId() + "}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(400));

            // M-03: 进行中场次下单后取消，sold_count 与 SKU 库存必须回滚
            int beforeSold = seckillGoodsMapper.selectById(ongoingSg.getId()).getSoldCount();
            int beforeSkuStock = goodsSkuMapper.selectById(6L).getStock();

            String resp = mockMvc.perform(post("/api/orders")
                            .header("Authorization", "Bearer " + buyerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"addressId\":1,\"directSkuId\":6,\"directQuantity\":1,\"seckillGoodsId\":" + ongoingSg.getId() + "}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            orderId = objectMapper.readTree(resp).path("data").get(0).path("id").asLong();

            assertEquals(beforeSold + 1, seckillGoodsMapper.selectById(ongoingSg.getId()).getSoldCount());
            assertEquals(beforeSkuStock - 1, goodsSkuMapper.selectById(6L).getStock());

            OrderItem oi = orderItemMapper.selectOne(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, orderId));
            assertEquals(ongoingSg.getId(), oi.getSeckillGoodsId());

            mockMvc.perform(patch("/api/orders/" + orderId + "/cancel")
                            .header("Authorization", "Bearer " + buyerToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            assertEquals(beforeSold, seckillGoodsMapper.selectById(ongoingSg.getId()).getSoldCount(), "取消秒杀订单后 sold_count 必须回滚");
            assertEquals(beforeSkuStock, goodsSkuMapper.selectById(6L).getStock());
        } finally {
            if (orderId != null) {
                jdbcTemplate.update("DELETE FROM order_item WHERE order_id = ?", orderId);
                jdbcTemplate.update("DELETE FROM trade_order WHERE id = ?", orderId);
            }
            jdbcTemplate.update("DELETE FROM seckill_goods WHERE id IN (?, ?)", futureSg.getId(), ongoingSg.getId());
            jdbcTemplate.update("DELETE FROM seckill_activity WHERE id IN (?, ?)", futureAct.getId(), ongoingAct.getId());
        }
    }

    /**
     * M-04 & L-04: 编辑商品增量保留 SKU、购物车显式标记失效项、非自营商品编辑关键字段触发复审
     */
    @Test
    void testM04L04IncrementalSkuUpdateCartInvalidItemAndReAudit() throws Exception {
        String seller2Token = login("seller2", "123456", "SELLER");
        String adminToken = login("admin", "123456", "ADMIN");
        String buyer2Token = login("buyer2", "123456", "BUYER");

        Long goodsId = null;
        List<Long> cartIds = new ArrayList<>();
        try {
            // seller2（非自营店铺）创建含 2 个 SKU 的商品并审核通过
            String createBody = """
                    {
                      "categoryId": 41,
                      "brandId": 5,
                      "name": "SKU增量测试咖啡杯",
                      "subtitle": "测试副标题",
                      "price": 199.00,
                      "skus": [
                        {"specText": "经典白", "price": 199.00, "stock": 20},
                        {"specText": "限量黑", "price": 229.00, "stock": 10}
                      ]
                    }
                    """;
            String createResp = mockMvc.perform(post("/api/goods")
                            .header("Authorization", "Bearer " + seller2Token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(createBody))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            goodsId = objectMapper.readTree(createResp).path("data").asLong();

            mockMvc.perform(patch("/api/goods/" + goodsId + "/audit")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"auditStatus\":\"APPROVED\",\"auditRemark\":\"通过\"}"))
                    .andExpect(status().isOk());

            List<GoodsSku> skus = goodsSkuMapper.selectList(
                    new LambdaQueryWrapper<GoodsSku>().eq(GoodsSku::getGoodsId, goodsId).orderByAsc(GoodsSku::getPrice));
            Long skuKeepId = skus.get(0).getId();
            Long skuRemoveId = skus.get(1).getId();

            // buyer2 将两个 SKU 都加入购物车
            for (Long sid : List.of(skuKeepId, skuRemoveId)) {
                String cResp = mockMvc.perform(post("/api/cart")
                                .header("Authorization", "Bearer " + buyer2Token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"goodsId\":" + goodsId + ",\"skuId\":" + sid + ",\"quantity\":1}"))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString();
                cartIds.add(objectMapper.readTree(cResp).path("data").asLong());
            }

            // seller2 编辑商品：保留 skuKeepId（改价为189）并删除 skuRemoveId
            String updateBody = String.format("""
                    {
                      "categoryId": 41,
                      "brandId": 5,
                      "name": "SKU增量测试咖啡杯-升级版",
                      "subtitle": "测试副标题",
                      "price": 189.00,
                      "skus": [
                        {"id": %d, "specText": "经典白", "price": 189.00, "stock": 25}
                      ]
                    }
                    """, skuKeepId);
            mockMvc.perform(put("/api/goods/" + goodsId)
                            .header("Authorization", "Bearer " + seller2Token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(updateBody))
                    .andExpect(status().isOk());

            // L-04: 非自营商品编辑名称/价格后，审核状态必须重置为 PENDING
            assertEquals("PENDING", goodsMapper.selectById(goodsId).getAuditStatus(),
                    "非自营商品编辑关键字段后审核状态应重置为 PENDING");

            // 管理员再次审核通过后验证购物车：skuKeepId 保留原 ID 且有效，skuRemoveId 显式标记为 invalid 而非静默丢失
            mockMvc.perform(patch("/api/goods/" + goodsId + "/audit")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"auditStatus\":\"APPROVED\",\"auditRemark\":\"复审通过\"}"))
                    .andExpect(status().isOk());

            String cartResp = mockMvc.perform(get("/api/cart")
                            .header("Authorization", "Bearer " + buyer2Token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.totalCount").value(2))
                    .andExpect(jsonPath("$.data.invalidCount").value(1))
                    .andReturn().getResponse().getContentAsString();

            JsonNode items = objectMapper.readTree(cartResp).path("data").path("shopGroups").get(0).path("items");
            boolean foundValidKept = false;
            boolean foundInvalidRemoved = false;
            for (JsonNode it : items) {
                if (it.path("skuId").asLong() == skuKeepId) {
                    assertTrue(it.path("valid").asBoolean());
                    assertEquals(0, new BigDecimal("189.00").compareTo(new BigDecimal(it.path("price").asText())));
                    foundValidKept = true;
                }
                if (it.path("skuId").asLong() == skuRemoveId) {
                    assertFalse(it.path("valid").asBoolean());
                    assertFalse(it.path("invalidReason").asText().isBlank());
                    foundInvalidRemoved = true;
                }
            }
            assertTrue(foundValidKept && foundInvalidRemoved, "购物车应保留未删SKU并显式标记已删SKU失效");
        } finally {
            for (Long cid : cartIds) {
                jdbcTemplate.update("DELETE FROM cart_item WHERE id = ?", cid);
            }
            if (goodsId != null) {
                jdbcTemplate.update("DELETE FROM goods_sku WHERE goods_id = ?", goodsId);
                jdbcTemplate.update("DELETE FROM goods WHERE id = ?", goodsId);
            }
        }
    }

    /**
     * M-05 / M-06 / O-04: HTTP 状态码语义、不泄露底层异常细节、CORS 白名单限制
     */
    @Test
    void testM05M06ExceptionSemanticsAndCorsWhitelist() throws Exception {
        // 非法路径参数 -> HTTP 400 且不含 Java 类型异常细节
        mockMvc.perform(get("/api/goods/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message", not(containsString("NumberFormat"))))
                .andExpect(jsonPath("$.message", not(containsString("java.lang"))));

        // 畸形 JSON -> HTTP 400 且不含 Jackson 异常细节
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message", not(containsString("Jackson"))))
                .andExpect(jsonPath("$.message", not(containsString("JSON parse error"))));

        // 未知路径 -> HTTP 404
        mockMvc.perform(get("/api/not-exist-path"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404))
                .andExpect(jsonPath("$.message", not(containsString("No static resource"))));

        // 不支持的 HTTP 方法 -> HTTP 405
        mockMvc.perform(post("/api/goods/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value(405));

        // M-06: CORS 非白名单来源被拒绝，白名单来源放行且不开启 allowCredentials
        mockMvc.perform(options("/api/goods")
                        .header("Origin", "https://evil.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));

        mockMvc.perform(options("/api/goods")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
    }

    /**
     * L-01 / L-02 / L-03 / O-01 / O-05 / O-06 / O-10 综合验证
     */
    @Test
    void testLowDefectsAndObservations() throws Exception {
        String adminToken = login("admin", "123456", "ADMIN");
        String seller1Token = login("seller1", "123456", "SELLER");
        String seller2Token = login("seller2", "123456", "SELLER");
        String buyerToken = login("buyer1", "123456", "BUYER");

        // L-01: 公开店铺列表不暴露 PENDING 店铺(id=3)和 ownerUsername；管理端接口可见
        String pubShopsResp = mockMvc.perform(get("/api/shops"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode pubShops = objectMapper.readTree(pubShopsResp).path("data");
        for (JsonNode s : pubShops) {
            assertNotEquals(3L, s.path("id").asLong(), "公开店铺列表不应包含待审核店铺");
            assertTrue(s.path("ownerUsername").isNull(), "公开店铺列表不应暴露店主用户名");
        }
        mockMvc.perform(get("/api/shops/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(ResultCode.SHOP_NOT_APPROVED.getCode()));
        String adminShopsResp = mockMvc.perform(get("/api/shops/admin").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode adminShops = objectMapper.readTree(adminShopsResp).path("data");
        boolean foundPendingShopInAdmin = false;
        for (JsonNode s : adminShops) {
            if (s.path("id").asLong() == 3L) {
                foundPendingShopInAdmin = true;
                assertFalse(s.path("ownerUsername").asText("").isBlank(), "管理端店铺列表应包含店主用户名");
            }
        }
        assertTrue(foundPendingShopInAdmin, "管理端店铺列表应可见待审核店铺(id=3)");

        // L-02: 未审核商品(id=11, 属 shop2)匿名不可访问，管理员与本店商家可预览
        mockMvc.perform(get("/api/goods/11"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(ResultCode.GOODS_OFF_SHELF.getCode()));
        mockMvc.perform(get("/api/goods/11").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        mockMvc.perform(get("/api/goods/11").header("Authorization", "Bearer " + seller2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        // L-03 & O-10: 删除含子分类的父分类被拦截；分类/品牌更新重名校验
        Long parentCatId = null;
        Long childCatId = null;
        Long tmpBrandId = null;
        Long futureCouponId = null;
        try {
            String pResp = mockMvc.perform(post("/api/categories")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"parentId\":0,\"name\":\"回归测试父分类\"}"))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            parentCatId = objectMapper.readTree(pResp).path("data").asLong();

            String cResp = mockMvc.perform(post("/api/categories")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"parentId\":" + parentCatId + ",\"name\":\"回归测试子分类\"}"))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            childCatId = objectMapper.readTree(cResp).path("data").asLong();

            // 删除父分类必须被拦截
            mockMvc.perform(delete("/api/categories/" + parentCatId)
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(ResultCode.CATEGORY_HAS_CHILDREN.getCode()));

            // O-10: 分类更新同级重名拦截
            mockMvc.perform(put("/api/categories/" + parentCatId)
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"parentId\":0,\"name\":\"手机数码\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(ResultCode.CATEGORY_NAME_EXISTS.getCode()));

            // O-10: 品牌更新重名拦截
            String bResp = mockMvc.perform(post("/api/brands")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"回归测试品牌\"}"))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            tmpBrandId = objectMapper.readTree(bResp).path("data").asLong();

            mockMvc.perform(put("/api/brands/" + tmpBrandId)
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"星耀 NovaTech\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(ResultCode.BRAND_NAME_EXISTS.getCode()));

            // O-01 & O-06: 不存在券返回 6001；未生效券返回 6002
            mockMvc.perform(post("/api/marketing/coupons/999999/receive")
                            .header("Authorization", "Bearer " + buyerToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(ResultCode.COUPON_NOT_FOUND.getCode()));

            Coupon futureCoupon = new Coupon();
            futureCoupon.setShopId(0L);
            futureCoupon.setTitle("未生效测试券");
            futureCoupon.setDiscountAmount(new BigDecimal("10.00"));
            futureCoupon.setMinSpend(new BigDecimal("100.00"));
            futureCoupon.setTotalCount(10);
            futureCoupon.setReceivedCount(0);
            futureCoupon.setStartTime(LocalDateTime.now().plusDays(1));
            futureCoupon.setEndTime(LocalDateTime.now().plusDays(10));
            futureCoupon.setStatus(1);
            futureCoupon.setCreateTime(LocalDateTime.now());
            futureCoupon.setUpdateTime(LocalDateTime.now());
            futureCoupon.setDeleted(0);
            couponMapper.insert(futureCoupon);
            futureCouponId = futureCoupon.getId();

            mockMvc.perform(post("/api/marketing/coupons/" + futureCouponId + "/receive")
                            .header("Authorization", "Bearer " + buyerToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(ResultCode.COUPON_UNAVAILABLE.getCode()));

            // O-05: 商家回复空评价内容返回 HTTP 400
            mockMvc.perform(patch("/api/comments/3/reply")
                            .header("Authorization", "Bearer " + seller1Token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"replyContent\":\"   \"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(400));

            // 删除子分类后再删父分类成功
            mockMvc.perform(delete("/api/categories/" + childCatId).header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
            mockMvc.perform(delete("/api/categories/" + parentCatId).header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        } finally {
            if (childCatId != null) jdbcTemplate.update("DELETE FROM category WHERE id = ?", childCatId);
            if (parentCatId != null) jdbcTemplate.update("DELETE FROM category WHERE id = ?", parentCatId);
            if (tmpBrandId != null) jdbcTemplate.update("DELETE FROM brand WHERE id = ?", tmpBrandId);
            if (futureCouponId != null) jdbcTemplate.update("DELETE FROM coupon WHERE id = ?", futureCouponId);
        }
    }

    /**
     * BUG-01: 20 并发同用户领取同一张优惠券，必须且只能成功 1 次，user_coupon 仅 1 条且库存仅扣 1
     */
    @Test
    void testBug01ConcurrentCouponReceiveOnceOnly() throws Exception {
        LocalDateTime now = LocalDateTime.now();
        Coupon coupon = new Coupon();
        coupon.setShopId(0L);
        coupon.setTitle("并发防重领测试券-" + UUID.randomUUID().toString().substring(0, 6));
        coupon.setDiscountAmount(new BigDecimal("20.00"));
        coupon.setMinSpend(new BigDecimal("100.00"));
        coupon.setTotalCount(50);
        coupon.setReceivedCount(0);
        coupon.setStartTime(now.minusHours(1));
        coupon.setEndTime(now.plusDays(7));
        coupon.setStatus(1);
        coupon.setCreateTime(now);
        coupon.setUpdateTime(now);
        coupon.setDeleted(0);
        couponMapper.insert(coupon);

        ExecutorService pool = Executors.newFixedThreadPool(20);
        try {
            int threads = 20;
            CountDownLatch ready = new CountDownLatch(threads);
            CountDownLatch start = new CountDownLatch(1);
            AtomicInteger successCount = new AtomicInteger(0);
            AtomicInteger duplicateOrUnavailable = new AtomicInteger(0);
            List<Future<?>> futures = new ArrayList<>();

            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    try {
                        start.await();
                        marketingService.receiveCoupon(4L, coupon.getId());
                        successCount.incrementAndGet();
                    } catch (BusinessException be) {
                        if (be.getCode() == ResultCode.COUPON_ALREADY_RECEIVED.getCode()
                                || be.getCode() == ResultCode.COUPON_UNAVAILABLE.getCode()) {
                            duplicateOrUnavailable.incrementAndGet();
                        } else {
                            throw be;
                        }
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                    }
                }));
            }

            ready.await();
            start.countDown();
            for (Future<?> f : futures) {
                f.get();
            }

            assertEquals(1, successCount.get(), "20 并发领券同用户只能成功 1 次");
            assertEquals(19, duplicateOrUnavailable.get(), "其余 19 次应返回 6003/6002");

            Long userCouponCount = userCouponMapper.selectCount(
                    new LambdaQueryWrapper<UserCoupon>()
                            .eq(UserCoupon::getUserId, 4L)
                            .eq(UserCoupon::getCouponId, coupon.getId()));
            assertEquals(1L, userCouponCount, "数据库中该用户该券记录必须恰好为 1 条");

            Coupon afterCoupon = couponMapper.selectById(coupon.getId());
            assertEquals(1, afterCoupon.getReceivedCount(), "优惠券 received_count 必须仅增加 1");
        } finally {
            pool.shutdownNow();
            jdbcTemplate.update("DELETE FROM user_coupon WHERE coupon_id = ?", coupon.getId());
            jdbcTemplate.update("DELETE FROM coupon WHERE id = ?", coupon.getId());
        }
    }

    /**
     * BUG-02: 支付接口对非法 orderIds 边界入参统一返回 HTTP 400 / code 400
     */
    @Test
    void testBug02OrderPayInvalidInputReturns400() throws Exception {
        String buyerToken = login("buyer1", "123456", "BUYER");

        // 构造超过 50 个元素的 orderIds 数组
        StringBuilder oversized = new StringBuilder("[");
        for (int i = 1; i <= 51; i++) {
            if (i > 1) oversized.append(',');
            oversized.append(i);
        }
        oversized.append(']');

        List<String> invalidPayloads = List.of(
                "{\"orderIds\":[null],\"payMethod\":\"BALANCE\"}",
                "{\"orderIds\":\"abc\",\"payMethod\":\"BALANCE\"}",
                "{\"orderIds\":[\"abc\"],\"payMethod\":\"BALANCE\"}",
                "{\"orderIds\":[],\"payMethod\":\"BALANCE\"}",
                "{\"orderIds\":[-1],\"payMethod\":\"BALANCE\"}",
                "{\"orderIds\":" + oversized + ",\"payMethod\":\"BALANCE\"}",
                "{}"
        );

        for (String payload : invalidPayloads) {
            mockMvc.perform(post("/api/orders/pay")
                            .header("Authorization", "Bearer " + buyerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(400));
        }
    }

    /**
     * OBS-03 / OBS-05 / OBS-06 / RISK-02:
     * 1. AI 未配置环境变量时优雅降级
     * 2. 伪造不同 X-Forwarded-For 不能绕过注册限流（第 21 次及换 XFF 后第 22 次均返回 429）
     * 3. 同账号连续 10 次密码错误触发账号防爆破锁定（第 11 次返回 429）
     */
    @Test
    void testObs030506AiFallbackAndRateLimit() throws Exception {
        // 1. 未配置环境变量时 AI 客服返回 configured=false 的友好降级提示
        mockMvc.perform(post("/api/ai/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"你好\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.configured").value(false));

        // 2. 每次更换伪造 X-Forwarded-For 请求 /api/auth/register，仍按 remoteAddr 限流无法绕过
        rateLimitInterceptor.reset();
        for (int i = 0; i < 20; i++) {
            mockMvc.perform(post("/api/auth/register")
                            .header("X-Forwarded-For", "198.51.100." + (i + 1))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"admin\",\"password\":\"123456\",\"nickname\":\"限流测试\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(ResultCode.USERNAME_EXISTS.getCode()));
        }
        mockMvc.perform(post("/api/auth/register")
                        .header("X-Forwarded-For", "203.0.113.201")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"123456\",\"nickname\":\"限流测试\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value(429));

        // 继续伪造新 XFF 依然必须返回 429
        mockMvc.perform(post("/api/auth/register")
                        .header("X-Forwarded-For", "203.0.113.202")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"123456\",\"nickname\":\"限流测试\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value(429));

        // 3. 账号维度防爆破：同账号连续 10 次密码错误后第 11 次返回 429
        rateLimitInterceptor.reset();
        loginAttemptGuard.reset();
        String probeUser = "brute_probe_" + UUID.randomUUID().toString().substring(0, 6);
        for (int i = 0; i < 10; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"" + probeUser + "\",\"password\":\"wrong_pwd\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(ResultCode.INVALID_CREDENTIALS.getCode()));
        }
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + probeUser + "\",\"password\":\"wrong_pwd\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value(429));
    }

    /**
     * DEF-01: 403 拒绝后同线程紧接匿名请求绝不继承上一个用户的 UserContext（覆盖 buyer 与 admin 变体）
     */
    @Test
    void testDef01NoUserContextLeakAfterForbidden() throws Exception {
        String buyerToken = login("buyer1", "123456", "BUYER");
        String adminToken = login("admin", "123456", "ADMIN");

        // 连续 100 次：buyer1 触发 403 -> 同线程立即匿名访问购物车与待审商品
        for (int i = 0; i < 100; i++) {
            mockMvc.perform(get("/api/users/page").header("Authorization", "Bearer " + buyerToken))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value(403));
            assertNull(UserContext.get(), "403 拒绝后 UserContext 必须已清空");

            mockMvc.perform(get("/api/cart"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value(401));
        }

        // 管理员变体 50 次：admin 访问仅限 SELLER 的接口触发 403 -> 同线程立即匿名访问管理端与待审商品
        for (int i = 0; i < 50; i++) {
            mockMvc.perform(get("/api/goods/seller").header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value(403));
            assertNull(UserContext.get(), "admin 触发 403 后 UserContext 必须已清空");

            mockMvc.perform(get("/api/users/page"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value(401));

            mockMvc.perform(get("/api/goods/11"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(ResultCode.GOODS_OFF_SHELF.getCode()));
        }
    }

    /**
     * DEF-02: 收藏/取消收藏连续往返 3 轮（含种子已收藏商品与未收藏商品）不触发唯一键冲突
     */
    @Test
    void testDef02FavoriteToggleRoundTripNoDuplicateError() throws Exception {
        String buyerToken = login("buyer1", "123456", "BUYER");
        try {
            // 种子已收藏商品(id=1)：连续 3 轮 取消 -> 再收藏
            for (int round = 0; round < 3; round++) {
                mockMvc.perform(post("/api/goods/1/favorite").header("Authorization", "Bearer " + buyerToken))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.code").value(200))
                        .andExpect(jsonPath("$.data").value(false));

                mockMvc.perform(post("/api/goods/1/favorite").header("Authorization", "Bearer " + buyerToken))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.code").value(200))
                        .andExpect(jsonPath("$.data").value(true));
            }

            // 未收藏商品(id=2)：连续 3 轮 收藏 -> 取消
            for (int round = 0; round < 3; round++) {
                mockMvc.perform(post("/api/goods/2/favorite").header("Authorization", "Bearer " + buyerToken))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.code").value(200))
                        .andExpect(jsonPath("$.data").value(true));

                mockMvc.perform(post("/api/goods/2/favorite").header("Authorization", "Bearer " + buyerToken))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.code").value(200))
                        .andExpect(jsonPath("$.data").value(false));
            }
        } finally {
            jdbcTemplate.update("DELETE FROM user_favorite WHERE user_id = 4 AND goods_id = 2");
        }
    }

    /**
     * RISK-01: AI 客服兼容 reasoning_content、<think> 标签剥离、空响应及上游 HTTP 异常优雅降级（不抛 500）
     */
    @Test
    void testRisk01AiReasoningParsingAndGracefulFallback() throws Exception {
        HttpServer mockServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        try {
            mockServer.createContext("/reasoning", exchange -> {
                byte[] bytes = "{\"choices\":[{\"message\":{\"content\":\"\",\"reasoning_content\":\"推荐这款降噪耳机\"}}]}"
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
            });
            mockServer.createContext("/think", exchange -> {
                byte[] bytes = "{\"choices\":[{\"message\":{\"content\":\"<think>内部思维链</think>支持7天无理由退换\"}}]}"
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
            });
            mockServer.createContext("/empty", exchange -> {
                byte[] bytes = "{\"choices\":[{\"message\":{\"content\":\"\"}}]}"
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
            });
            mockServer.createContext("/error", exchange -> {
                byte[] bytes = "upstream busy".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(503, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
            });
            mockServer.start();
            int port = mockServer.getAddress().getPort();

            AiChatDTO dto = new AiChatDTO();
            dto.setMessage("推荐一款耳机");

            AiChatServiceImpl svc = new AiChatServiceImpl(objectMapper);
            ReflectionTestUtils.setField(svc, "apiKey", "\"test-key\"");
            ReflectionTestUtils.setField(svc, "model", "qwen3");
            ReflectionTestUtils.setField(svc, "connectTimeoutMs", 2000);
            ReflectionTestUtils.setField(svc, "readTimeoutMs", 3000);

            // 1. reasoning_content 兼容
            ReflectionTestUtils.setField(svc, "apiUrl", "http://127.0.0.1:" + port + "/reasoning");
            AiChatVO r1 = svc.chat(dto);
            assertTrue(r1.getConfigured());
            assertEquals("推荐这款降噪耳机", r1.getReply());

            // 2. <think> 思考过程剥离
            ReflectionTestUtils.setField(svc, "apiUrl", "http://127.0.0.1:" + port + "/think");
            AiChatVO r2 = svc.chat(dto);
            assertTrue(r2.getConfigured());
            assertEquals("支持7天无理由退换", r2.getReply());

            // 3. 空 content 优雅降级，不抛 500
            ReflectionTestUtils.setField(svc, "apiUrl", "http://127.0.0.1:" + port + "/empty");
            AiChatVO r3 = svc.chat(dto);
            assertTrue(r3.getConfigured());
            assertFalse(r3.getReply().isBlank());

            // 4. 上游 503 异常优雅降级，不抛 500
            ReflectionTestUtils.setField(svc, "apiUrl", "http://127.0.0.1:" + port + "/error");
            AiChatVO r4 = svc.chat(dto);
            assertTrue(r4.getConfigured());
            assertFalse(r4.getReply().isBlank());
        } finally {
            mockServer.stop(0);
        }
    }

    /**
     * Round4 DEF-01: 不存在的商品加购返回 3005 (GOODS_NOT_FOUND)，待审/下架商品返回 3008 (GOODS_OFF_SHELF)，不存在 SKU 返回 3006
     */
    @Test
    void testRound4Def01CartNonExistentGoodsReturns3005() throws Exception {
        String buyerToken = login("buyer1", "123456", "BUYER");

        // 1. 不存在的商品 ID -> 3005
        mockMvc.perform(post("/api/cart")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goodsId\":999999,\"skuId\":1,\"quantity\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(ResultCode.GOODS_NOT_FOUND.getCode()));

        // 2. 存在但待审核的商品 (goodsId=11) -> 3008
        GoodsSku pendingSku = goodsSkuMapper.selectList(
                new LambdaQueryWrapper<GoodsSku>().eq(GoodsSku::getGoodsId, 11L)).get(0);
        mockMvc.perform(post("/api/cart")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goodsId\":11,\"skuId\":" + pendingSku.getId() + ",\"quantity\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(ResultCode.GOODS_OFF_SHELF.getCode()));

        // 3. 商品存在但 SKU 不存在 -> 3006
        mockMvc.perform(post("/api/cart")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goodsId\":1,\"skuId\":999999,\"quantity\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(ResultCode.SKU_NOT_FOUND.getCode()));
    }

    /**
     * Round4 DEF-02: 商品详情富文本存储型 XSS 防护（写入清洗 + 更新清洗 + 读取纵深清洗 + API 安全响应头）
     */
    @Test
    void testRound4Def02StoredXssSanitizationAndSecurityHeaders() throws Exception {
        String seller1Token = login("seller1", "123456", "SELLER");
        Long goodsId = null;
        try {
            // 1. 自营店铺创建商品（免审直上）携带多类 XSS 载荷与正常富文本结构
            String xssHtml = "<div class=\"goods-rich-detail\"><h3>安全标题</h3><p>支持<b>正品</b>保障</p>"
                    + "<img src=x onerror=\"document.title='XSS_EXECUTED'\">"
                    + "<img src=\"/images/products/phone.jpg\" alt=\"主图\" onerror=\"alert(1)\">"
                    + "<script>alert(1)</script><svg onload=alert(1)></svg>"
                    + "<iframe src=\"https://evil.example\"></iframe>"
                    + "<a href=\"javascript:alert(1)\">恶意链接</a>"
                    + "<a href=\"https://example.com\" target=\"_blank\">官方说明</a></div>";

            String payload = objectMapper.writeValueAsString(java.util.Map.of(
                    "categoryId", 11,
                    "brandId", 1,
                    "name", "XSS防御测试商品-" + UUID.randomUUID().toString().substring(0, 6),
                    "subtitle", "安全回归测试",
                    "price", new BigDecimal("299.00"),
                    "detailHtml", xssHtml,
                    "skus", List.of(java.util.Map.of("specText", "标准版", "price", new BigDecimal("299.00"), "stock", 10))
            ));

            String createResp = mockMvc.perform(post("/api/goods")
                            .header("Authorization", "Bearer " + seller1Token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            goodsId = objectMapper.readTree(createResp).path("data").asLong();

            // 校验落库内容已彻底清洗，同时保留合法富文本结构
            Goods saved = goodsMapper.selectById(goodsId);
            assertNotNull(saved);
            assertEquals("APPROVED", saved.getAuditStatus());
            String dbHtml = saved.getDetailHtml();
            assertFalse(dbHtml.toLowerCase().contains("onerror"), "落库 detail_html 不得含 onerror");
            assertFalse(dbHtml.toLowerCase().contains("<script"), "落库 detail_html 不得含 script");
            assertFalse(dbHtml.toLowerCase().contains("<svg"), "落库 detail_html 不得含 svg");
            assertFalse(dbHtml.toLowerCase().contains("<iframe"), "落库 detail_html 不得含 iframe");
            assertFalse(dbHtml.toLowerCase().contains("javascript:"), "落库 detail_html 不得含 javascript: 伪协议");
            assertFalse(dbHtml.contains("XSS_EXECUTED"), "落库 detail_html 不得保留 XSS 载荷");
            assertTrue(dbHtml.contains("goods-rich-detail"), "应保留合法 class");
            assertTrue(dbHtml.contains("<h3>安全标题</h3>"), "应保留合法标题标签");
            assertTrue(dbHtml.contains("<b>正品</b>"), "应保留合法加粗标签");
            assertTrue(dbHtml.contains("/images/products/phone.jpg"), "应保留合法站内图片链接");
            assertTrue(dbHtml.contains("rel=\"noopener noreferrer\""), "外链应强制添加 noopener noreferrer");

            // 校验公开详情接口返回安全内容与安全响应头
            String detailResp = mockMvc.perform(get("/api/goods/" + goodsId))
                    .andExpect(status().isOk())
                    .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                    .andExpect(header().string("X-Frame-Options", "DENY"))
                    .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"))
                    .andExpect(header().string("Content-Security-Policy", containsString("default-src 'none'")))
                    .andExpect(jsonPath("$.code").value(200))
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            String apiHtml = objectMapper.readTree(detailResp).path("data").path("detailHtml").asText();
            assertFalse(apiHtml.toLowerCase().contains("onerror"));
            assertFalse(apiHtml.toLowerCase().contains("<script"));
            assertTrue(apiHtml.contains("<h3>安全标题</h3>"));

            // 2. 更新接口提交纯 XSS 载荷 -> 清洗后不得残留危险脚本
            String updatePayload = objectMapper.writeValueAsString(java.util.Map.of(
                    "categoryId", 11,
                    "brandId", 1,
                    "name", saved.getName(),
                    "subtitle", "安全更新测试",
                    "price", new BigDecimal("299.00"),
                    "detailHtml", "<img src=x onerror=\"alert(2)\"><script>evil()</script>",
                    "skus", List.of(java.util.Map.of("specText", "标准版", "price", new BigDecimal("299.00"), "stock", 10))
            ));
            mockMvc.perform(put("/api/goods/" + goodsId)
                            .header("Authorization", "Bearer " + seller1Token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(updatePayload))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            String updatedDbHtml = goodsMapper.selectById(goodsId).getDetailHtml();
            assertEquals("", updatedDbHtml, "纯恶意 XSS 载荷经更新清洗后应置空");

            // 3. 读取层纵深防御：即使数据库历史记录存在脏 HTML，GET /api/goods/{id} 仍必须清洗输出
            jdbcTemplate.update("UPDATE goods SET detail_html = ? WHERE id = ?",
                    "<img src=x onerror=\"document.title='XSS_LEGACY'\"><p>历史安全文案</p>", goodsId);
            String legacyResp = mockMvc.perform(get("/api/goods/" + goodsId))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            String legacyApiHtml = objectMapper.readTree(legacyResp).path("data").path("detailHtml").asText();
            assertEquals("<p>历史安全文案</p>", legacyApiHtml);
            assertEquals("", HtmlSanitizer.sanitize("<img src=\"//evil.example/a.png\" onerror=alert(1)>"));
        } finally {
            if (goodsId != null) {
                jdbcTemplate.update("DELETE FROM goods_sku WHERE goods_id = ?", goodsId);
                jdbcTemplate.update("DELETE FROM goods WHERE id = ?", goodsId);
            }
        }
    }

    /**
     * 图片上传接口安全校验、角色权限隔离与 /uploads/** 静态资源访问验证
     */
    @Test
    void testImageUploadSecurityAndStaticServing() throws Exception {
        String sellerToken = login("seller1", "123456", "SELLER");
        String buyerToken = login("buyer1", "123456", "BUYER");

        // 构造真实合法的 4x4 PNG 字节流
        BufferedImage img = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        byte[] validPngBytes = baos.toByteArray();

        List<Path> createdFiles = new ArrayList<>();
        try {
            // 1. 未登录禁止上传 -> 401
            mockMvc.perform(multipart("/api/files/upload")
                            .file(new MockMultipartFile("file", "demo.png", "image/png", validPngBytes))
                            .param("bizType", "goods"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value(401));

            // 2. 商家上传合法商品图片 -> 200 且可通过 /uploads/** 访问
            String uploadResp = mockMvc.perform(multipart("/api/files/upload")
                            .file(new MockMultipartFile("file", "product.png", "image/png", validPngBytes))
                            .param("bizType", "goods")
                            .header("Authorization", "Bearer " + sellerToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.url", containsString("/uploads/goods/")))
                    .andExpect(jsonPath("$.data.contentType").value("image/png"))
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

            String uploadedUrl = objectMapper.readTree(uploadResp).path("data").path("url").asText();
            Path storedPath = Paths.get(uploadDir).toAbsolutePath().normalize()
                    .resolve(uploadedUrl.replaceFirst("^/uploads/", ""));
            createdFiles.add(storedPath);
            assertTrue(Files.exists(storedPath), "上传的图片应落盘至本地上传目录");

            mockMvc.perform(get(uploadedUrl))
                    .andExpect(status().isOk())
                    .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                    .andExpect(content().contentTypeCompatibleWith(MediaType.IMAGE_PNG));

            // 3. 拒绝 SVG 上传（防御存储型 XSS）
            byte[] svgBytes = "<svg xmlns=\"http://www.w3.org/2000/svg\" onload=\"alert(1)\"></svg>".getBytes(StandardCharsets.UTF_8);
            mockMvc.perform(multipart("/api/files/upload")
                            .file(new MockMultipartFile("file", "evil.svg", "image/svg+xml", svgBytes))
                            .param("bizType", "goods")
                            .header("Authorization", "Bearer " + sellerToken))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(400));

            // 4. 拒绝伪造 .jpg 后缀的脚本文件
            byte[] fakeJpgBytes = "<script>alert('xss')</script>".getBytes(StandardCharsets.UTF_8);
            mockMvc.perform(multipart("/api/files/upload")
                            .file(new MockMultipartFile("file", "fake.jpg", "image/jpeg", fakeJpgBytes))
                            .param("bizType", "goods")
                            .header("Authorization", "Bearer " + sellerToken))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(400));

            // 5. 买家无权上传商品图或首页轮播图 -> 403
            mockMvc.perform(multipart("/api/files/upload")
                            .file(new MockMultipartFile("file", "p.png", "image/png", validPngBytes))
                            .param("bizType", "goods")
                            .header("Authorization", "Bearer " + buyerToken))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value(403));

            // 6. 买家可正常上传个人头像 -> 200
            String avatarResp = mockMvc.perform(multipart("/api/files/upload")
                            .file(new MockMultipartFile("file", "avatar.png", "image/png", validPngBytes))
                            .param("bizType", "avatar")
                            .header("Authorization", "Bearer " + buyerToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andExpect(jsonPath("$.data.url", containsString("/uploads/avatar/")))
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

            String avatarUrl = objectMapper.readTree(avatarResp).path("data").path("url").asText();
            createdFiles.add(Paths.get(uploadDir).toAbsolutePath().normalize()
                    .resolve(avatarUrl.replaceFirst("^/uploads/", "")));
        } finally {
            for (Path p : createdFiles) {
                Files.deleteIfExists(p);
            }
        }
    }

    /**
     * TEST_REPORT D-1: 新建优惠券与秒杀活动在创建后 0ms 内必须立即在公开列表可见且可领取/可下单（杜绝 DATETIME(0) 进位窗口）
     */
    @Test
    void testReportD1ImmediateCouponAndSeckillAvailability() throws Exception {
        String adminToken = login("admin", "123456", "ADMIN");
        String buyerToken = login("buyer1", "123456", "BUYER");
        List<Long> createdCouponIds = new ArrayList<>();
        Long actId = null;
        Long sgId = null;
        Long orderId = null;
        try {
            // 连续 6 轮：创建优惠券 -> 立即查询公开券列表 -> 立即领取，每轮必须 100% 命中且成功
            for (int round = 0; round < 6; round++) {
                String createResp = mockMvc.perform(post("/api/marketing/coupons")
                                .header("Authorization", "Bearer " + adminToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"title\":\"D1即时可用测试券-" + round + "\",\"discountAmount\":15,\"minSpend\":100,\"totalCount\":20}"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.code").value(200))
                        .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
                long couponId = objectMapper.readTree(createResp).path("data").asLong();
                createdCouponIds.add(couponId);

                String pubResp = mockMvc.perform(get("/api/marketing/coupons")
                                .header("Authorization", "Bearer " + buyerToken))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
                boolean visible = false;
                for (JsonNode c : objectMapper.readTree(pubResp).path("data")) {
                    if (c.path("id").asLong() == couponId) {
                        visible = true;
                        break;
                    }
                }
                assertTrue(visible, "第 " + round + " 轮新建优惠券必须立即出现在公开列表中");

                mockMvc.perform(post("/api/marketing/coupons/" + couponId + "/receive")
                                .header("Authorization", "Bearer " + buyerToken))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.code").value(200));
            }

            // 新建秒杀场次 -> 绑定商品 -> 立即下单必须成功
            String actResp = mockMvc.perform(post("/api/marketing/seckill/activities")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"title\":\"D1即时秒杀测试场\",\"timeSlot\":\"即时场\",\"status\":1}"))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            actId = objectMapper.readTree(actResp).path("data").asLong();

            String sgResp = mockMvc.perform(post("/api/marketing/seckill/goods")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"activityId\":" + actId + ",\"goodsId\":3,\"skuId\":6,\"seckillPrice\":888,\"seckillStock\":10}"))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            sgId = objectMapper.readTree(sgResp).path("data").asLong();

            String orderResp = mockMvc.perform(post("/api/orders")
                            .header("Authorization", "Bearer " + buyerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"addressId\":1,\"directSkuId\":6,\"directQuantity\":1,\"seckillGoodsId\":" + sgId + "}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            orderId = objectMapper.readTree(orderResp).path("data").get(0).path("id").asLong();

            // 取消回滚库存与秒杀销量
            mockMvc.perform(patch("/api/orders/" + orderId + "/cancel")
                            .header("Authorization", "Bearer " + buyerToken))
                    .andExpect(status().isOk());
        } finally {
            if (orderId != null) {
                jdbcTemplate.update("DELETE FROM order_item WHERE order_id = ?", orderId);
                jdbcTemplate.update("DELETE FROM trade_order WHERE id = ?", orderId);
            }
            if (sgId != null) jdbcTemplate.update("DELETE FROM seckill_goods WHERE id = ?", sgId);
            if (actId != null) jdbcTemplate.update("DELETE FROM seckill_activity WHERE id = ?", actId);
            for (Long cid : createdCouponIds) {
                jdbcTemplate.update("DELETE FROM user_coupon WHERE coupon_id = ?", cid);
                jdbcTemplate.update("DELETE FROM coupon WHERE id = ?", cid);
            }
        }
    }

    /**
     * TEST_REPORT R-1: 模拟第三方支付（WECHAT/ALIPAY）订单售后退款通过后，不向站内余额虚增入账，但同步扣回赠送积分并回滚库存/销量
     */
    @Test
    void testReportR1ThirdPartyRefundDoesNotInflateBalance() throws Exception {
        String buyerToken = login("buyer1", "123456", "BUYER");
        String sellerToken = login("seller1", "123456", "SELLER");

        User beforeBuyer = userMapper.selectById(4L);
        GoodsSku beforeSku = goodsSkuMapper.selectById(10L);
        Goods beforeGoods = goodsMapper.selectById(5L);

        Long orderId = null;
        Long afterSaleId = null;
        try {
            String createResp = mockMvc.perform(post("/api/orders")
                            .header("Authorization", "Bearer " + buyerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"addressId\":1,\"directSkuId\":10,\"directQuantity\":1}"))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            orderId = objectMapper.readTree(createResp).path("data").get(0).path("id").asLong();

            // 微信模拟支付：不扣站内余额、赠送积分
            mockMvc.perform(post("/api/orders/pay")
                            .header("Authorization", "Bearer " + buyerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"orderIds\":[" + orderId + "],\"payMethod\":\"WECHAT\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            User afterPayBuyer = userMapper.selectById(4L);
            assertEquals(0, beforeBuyer.getBalance().compareTo(afterPayBuyer.getBalance()), "第三方模拟支付不应扣减站内余额");
            assertTrue(afterPayBuyer.getPoints() > beforeBuyer.getPoints(), "支付后应赠送积分");

            // 申请售后并审核通过
            String asResp = mockMvc.perform(post("/api/after-sales")
                            .header("Authorization", "Bearer " + buyerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"orderId\":" + orderId + ",\"serviceType\":\"REFUND_ONLY\",\"reason\":\"R1资金防虚增回归\"}"))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            afterSaleId = objectMapper.readTree(asResp).path("data").asLong();

            mockMvc.perform(patch("/api/after-sales/" + afterSaleId + "/handle")
                            .header("Authorization", "Bearer " + sellerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"auditStatus\":\"APPROVED\",\"auditRemark\":\"原渠道退款\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            User afterRefundBuyer = userMapper.selectById(4L);
            assertEquals(0, beforeBuyer.getBalance().compareTo(afterRefundBuyer.getBalance()),
                    "第三方支付退款不得向站内余额入账（防止余额虚增）");
            assertEquals(beforeBuyer.getPoints(), afterRefundBuyer.getPoints(), "退款后赠送积分必须扣回");
            assertEquals(beforeSku.getStock(), goodsSkuMapper.selectById(10L).getStock(), "SKU 库存必须回滚");
            assertEquals(beforeGoods.getSalesCount(), goodsMapper.selectById(5L).getSalesCount(), "SPU 销量必须回滚");
        } finally {
            if (afterSaleId != null) jdbcTemplate.update("DELETE FROM after_sale WHERE id = ?", afterSaleId);
            if (orderId != null) {
                jdbcTemplate.update("DELETE FROM order_item WHERE order_id = ?", orderId);
                jdbcTemplate.update("DELETE FROM trade_order WHERE id = ?", orderId);
            }
        }
    }

    /**
     * TEST_REPORT R-2: 公开秒杀接口过滤已过期场次，管理端接口 /api/marketing/seckill/admin 返回全量场次
     */
    @Test
    void testReportR2ExpiredSeckillFilteredFromPublicApi() throws Exception {
        String adminToken = login("admin", "123456", "ADMIN");
        LocalDateTime now = LocalDateTime.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS);

        SeckillActivity expiredAct = new SeckillActivity();
        expiredAct.setTitle("R2已过期秒杀场");
        expiredAct.setTimeSlot("昨日场");
        expiredAct.setStartTime(now.minusHours(8));
        expiredAct.setEndTime(now.minusHours(1));
        expiredAct.setStatus(1);
        expiredAct.setCreateTime(now.minusHours(8));
        expiredAct.setUpdateTime(now.minusHours(8));
        expiredAct.setDeleted(0);
        seckillActivityMapper.insert(expiredAct);

        SeckillActivity activeAct = new SeckillActivity();
        activeAct.setTitle("R2进行中秒杀场");
        activeAct.setTimeSlot("实时场");
        activeAct.setStartTime(now.minusHours(1));
        activeAct.setEndTime(now.plusHours(3));
        activeAct.setStatus(1);
        activeAct.setCreateTime(now);
        activeAct.setUpdateTime(now);
        activeAct.setDeleted(0);
        seckillActivityMapper.insert(activeAct);

        try {
            String pubResp = mockMvc.perform(get("/api/marketing/seckill"))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            boolean expiredInPub = false;
            boolean activeInPub = false;
            for (JsonNode act : objectMapper.readTree(pubResp).path("data")) {
                long id = act.path("id").asLong();
                if (id == expiredAct.getId()) expiredInPub = true;
                if (id == activeAct.getId()) activeInPub = true;
            }
            assertFalse(expiredInPub, "公开秒杀接口不应返回已过期场次");
            assertTrue(activeInPub, "公开秒杀接口应返回未过期进行中场次");

            String adminResp = mockMvc.perform(get("/api/marketing/seckill/admin")
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            boolean expiredInAdmin = false;
            boolean activeInAdmin = false;
            for (JsonNode act : objectMapper.readTree(adminResp).path("data")) {
                long id = act.path("id").asLong();
                if (id == expiredAct.getId()) expiredInAdmin = true;
                if (id == activeAct.getId()) activeInAdmin = true;
            }
            assertTrue(expiredInAdmin && activeInAdmin, "管理端秒杀接口应可见全量（含已过期）场次");
        } finally {
            jdbcTemplate.update("DELETE FROM seckill_activity WHERE id IN (?, ?)", expiredAct.getId(), activeAct.getId());
        }
    }

    /**
     * TEST_REPORT O-1: 删除默认收货地址后自动将最近更新的剩余地址补选为默认地址
     */
    @Test
    void testReportO1DeleteDefaultAddressPromotesNextDefault() throws Exception {
        String buyer2Token = login("buyer2", "123456", "BUYER");
        Long addrAId = null;
        Long addrBId = null;
        try {
            String respA = mockMvc.perform(post("/api/addresses")
                            .header("Authorization", "Bearer " + buyer2Token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"receiverName\":\"林清浅\",\"receiverPhone\":\"13987654321\",\"province\":\"北京市\",\"city\":\"北京市\",\"district\":\"朝阳区\",\"detailAddress\":\"测试地址A\",\"isDefault\":0}"))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            addrAId = objectMapper.readTree(respA).path("data").asLong();

            String respB = mockMvc.perform(post("/api/addresses")
                            .header("Authorization", "Bearer " + buyer2Token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"receiverName\":\"林清浅\",\"receiverPhone\":\"13987654321\",\"province\":\"北京市\",\"city\":\"北京市\",\"district\":\"海淀区\",\"detailAddress\":\"测试默认地址B\",\"isDefault\":1}"))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            addrBId = objectMapper.readTree(respB).path("data").asLong();

            assertEquals(1, userAddressMapper.selectById(addrBId).getIsDefault());

            // 删除当前默认地址 B -> 系统必须自动补选一个剩余地址为默认
            mockMvc.perform(delete("/api/addresses/" + addrBId)
                            .header("Authorization", "Bearer " + buyer2Token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            String listResp = mockMvc.perform(get("/api/addresses")
                            .header("Authorization", "Bearer " + buyer2Token))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            int defaultCount = 0;
            for (JsonNode a : objectMapper.readTree(listResp).path("data")) {
                if (a.path("isDefault").asInt() == 1) {
                    defaultCount++;
                }
            }
            assertEquals(1, defaultCount, "删除默认收货地址后应自动补选 1 条剩余地址为默认地址");
        } finally {
            if (addrAId != null) jdbcTemplate.update("DELETE FROM user_address WHERE id = ?", addrAId);
            if (addrBId != null) jdbcTemplate.update("DELETE FROM user_address WHERE id = ?", addrBId);
            jdbcTemplate.update("UPDATE user_address SET is_default = 1 WHERE id = 3");
        }
    }

    /**
     * TEST_REPORT O-2: AI 客服上游偶发 503 时自动重试一次并成功恢复
     */
    @Test
    void testReportO2AiTransient503RetrySucceeds() throws Exception {
        HttpServer mockServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicInteger calls = new AtomicInteger(0);
        try {
            mockServer.createContext("/flaky", exchange -> {
                int n = calls.incrementAndGet();
                if (n == 1) {
                    byte[] err = "temporary 503".getBytes(StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(503, err.length);
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(err);
                    }
                } else {
                    byte[] ok = "{\"choices\":[{\"message\":{\"content\":\"重试恢复成功\"}}]}"
                            .getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().add("Content-Type", "application/json");
                    exchange.sendResponseHeaders(200, ok.length);
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(ok);
                    }
                }
            });
            mockServer.start();
            int port = mockServer.getAddress().getPort();

            AiChatServiceImpl svc = new AiChatServiceImpl(objectMapper);
            ReflectionTestUtils.setField(svc, "apiUrl", "http://127.0.0.1:" + port + "/flaky");
            ReflectionTestUtils.setField(svc, "apiKey", "test-key");
            ReflectionTestUtils.setField(svc, "model", "qwen3");
            ReflectionTestUtils.setField(svc, "connectTimeoutMs", 2000);
            ReflectionTestUtils.setField(svc, "readTimeoutMs", 3000);
            ReflectionTestUtils.setField(svc, "maxRetries", 1);

            AiChatDTO dto = new AiChatDTO();
            dto.setMessage("测试重试");
            AiChatVO res = svc.chat(dto);
            assertEquals(2, calls.get(), "上游首次 503 后应触发 1 次自动重试");
            assertTrue(res.getConfigured());
            assertEquals("重试恢复成功", res.getReply());
        } finally {
            mockServer.stop(0);
        }
    }

    /**
     * TEST_REPORT O-3: 自助注册买家默认获赠 ¥1000 余额与 100 积分；管理员后台创建账号默认 0 余额与 0 积分
     */
    @Test
    void testReportO3RegisterVsAdminCreateInitialBalance() throws Exception {
        String adminToken = login("admin", "123456", "ADMIN");
        String regName = "reg_gift_" + UUID.randomUUID().toString().substring(0, 8);
        String admName = "adm_user_" + UUID.randomUUID().toString().substring(0, 8);
        Long regUserId = null;
        Long admUserId = null;
        try {
            String regResp = mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"" + regName + "\",\"password\":\"123456\",\"nickname\":\"自助注册买家\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            JsonNode regUser = objectMapper.readTree(regResp).path("data").path("user");
            regUserId = regUser.path("id").asLong();
            assertEquals(0, new BigDecimal("1000.00").compareTo(new BigDecimal(regUser.path("balance").asText())));
            assertEquals(100, regUser.path("points").asInt());

            String admResp = mockMvc.perform(post("/api/users")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"" + admName + "\",\"password\":\"123456\",\"nickname\":\"后台新建账号\",\"role\":\"SELLER\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200))
                    .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
            admUserId = objectMapper.readTree(admResp).path("data").asLong();
            User created = userMapper.selectById(admUserId);
            assertNotNull(created);
            assertEquals(0, BigDecimal.ZERO.compareTo(created.getBalance()), "管理员创建的账号默认余额应为 0");
            assertEquals(0, created.getPoints(), "管理员创建的账号默认积分应为 0");
        } finally {
            if (regUserId != null) jdbcTemplate.update("DELETE FROM sys_user WHERE id = ?", regUserId);
            if (admUserId != null) jdbcTemplate.update("DELETE FROM sys_user WHERE id = ?", admUserId);
        }
    }

    /**
     * AI 接口地址规范化：支持标准 Base URL（/api/v1、/api/v1/）自动补全 /chat/completions，同时向下兼容完整路径与 query 参数
     */
    @Test
    void testAiBaseUrlAutoAppendsChatCompletions() throws Exception {
        List<String> capturedUris = Collections.synchronizedList(new ArrayList<>());
        HttpServer mockServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        try {
            mockServer.createContext("/", exchange -> {
                String requestUri = exchange.getRequestURI().toString();
                capturedUris.add(requestUri);
                if ("/api/v1/chat/completions".equals(requestUri)
                        || "/openai/deployments/qwen/chat/completions?api-version=2024-02-01".equals(requestUri)) {
                    byte[] ok = "{\"choices\":[{\"message\":{\"content\":\"标准接口调用成功\"}}]}"
                            .getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().add("Content-Type", "application/json");
                    exchange.sendResponseHeaders(200, ok.length);
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(ok);
                    }
                } else {
                    byte[] notFound = "not found".getBytes(StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(404, notFound.length);
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(notFound);
                    }
                }
            });
            mockServer.start();
            int port = mockServer.getAddress().getPort();

            AiChatServiceImpl svc = new AiChatServiceImpl(objectMapper);
            ReflectionTestUtils.setField(svc, "apiKey", "test-key");
            ReflectionTestUtils.setField(svc, "model", "qwen3");
            ReflectionTestUtils.setField(svc, "connectTimeoutMs", 2000);
            ReflectionTestUtils.setField(svc, "readTimeoutMs", 3000);
            ReflectionTestUtils.setField(svc, "maxRetries", 0);

            AiChatDTO dto = new AiChatDTO();
            dto.setMessage("测试标准 Base URL");

            // 1. 标准 Base URL（不带尾部斜杠）
            ReflectionTestUtils.setField(svc, "apiUrl", "http://127.0.0.1:" + port + "/api/v1");
            AiChatVO r1 = svc.chat(dto);
            assertTrue(r1.getConfigured());
            assertEquals("标准接口调用成功", r1.getReply());

            // 2. 标准 Base URL（带尾部斜杠）
            ReflectionTestUtils.setField(svc, "apiUrl", "http://127.0.0.1:" + port + "/api/v1/");
            AiChatVO r2 = svc.chat(dto);
            assertTrue(r2.getConfigured());
            assertEquals("标准接口调用成功", r2.getReply());

            // 3. 完整地址（向下兼容，不重复拼接）
            ReflectionTestUtils.setField(svc, "apiUrl", "http://127.0.0.1:" + port + "/api/v1/chat/completions");
            AiChatVO r3 = svc.chat(dto);
            assertTrue(r3.getConfigured());
            assertEquals("标准接口调用成功", r3.getReply());

            // 4. 带 query 参数的完整地址（如 Azure OpenAI）
            ReflectionTestUtils.setField(svc, "apiUrl",
                    "http://127.0.0.1:" + port + "/openai/deployments/qwen/chat/completions?api-version=2024-02-01");
            AiChatVO r4 = svc.chat(dto);
            assertTrue(r4.getConfigured());
            assertEquals("标准接口调用成功", r4.getReply());

            assertEquals(List.of(
                    "/api/v1/chat/completions",
                    "/api/v1/chat/completions",
                    "/api/v1/chat/completions",
                    "/openai/deployments/qwen/chat/completions?api-version=2024-02-01"
            ), capturedUris);
        } finally {
            mockServer.stop(0);
        }
    }
}
