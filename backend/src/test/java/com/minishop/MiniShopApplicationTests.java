package com.minishop;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.minishop.common.exception.BusinessException;
import com.minishop.common.result.ResultCode;
import com.minishop.dto.UserCreateDTO;
import com.minishop.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class MiniShopApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserService userService;

    @Autowired
    private Environment environment;

    private String loginAndGetToken(String username, String expectedRole) throws Exception {
        String body = String.format("{\"username\":\"%s\",\"password\":\"123456\",\"expectedRole\":\"%s\"}", username, expectedRole);
        String resp = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andReturn().getResponse().getContentAsString();
        JsonNode root = objectMapper.readTree(resp);
        String token = root.path("data").path("token").asText();
        assertFalse(token.isBlank());
        return token;
    }

    @Test
    void testThreeLayerArchitectureAndAllPortalEndpoints() throws Exception {
        // 1. 验证三层架构业务校验规则（重复用户名抛 USERNAME_EXISTS）
        UserCreateDTO dup = new UserCreateDTO();
        dup.setUsername("admin");
        dup.setPassword("123456");
        dup.setNickname("重复测试");
        BusinessException ex = assertThrows(BusinessException.class, () -> userService.create(dup));
        assertEquals(ResultCode.USERNAME_EXISTS, ex.getResultCode());

        // 2. 验证三端登录与 JWT 签发
        String adminToken = loginAndGetToken("admin", "ADMIN");
        String sellerToken = loginAndGetToken("seller1", "SELLER");
        String buyerToken = loginAndGetToken("buyer1", "BUYER");

        // 3. 验证公共前台商城接口
        mockMvc.perform(get("/api/goods"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").isNumber());

        mockMvc.perform(get("/api/goods/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.skus").isArray());

        mockMvc.perform(get("/api/categories/tree"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(get("/api/marketing/banners"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(get("/api/marketing/seckill"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        // 4. 验证买家端鉴权接口与角色越权拦截
        mockMvc.perform(get("/api/cart").header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        mockMvc.perform(get("/api/dashboard/admin").header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403));

        // 5. 验证商家端与管理端核心接口（含三层架构 UserController.list）
        mockMvc.perform(get("/api/dashboard/seller").header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.shop.shopName").isNotEmpty());

        mockMvc.perform(get("/api/dashboard/admin").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.trendDates.length()").value(7));

        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isArray());

        // 6. 若项目根目录存在 .env 文件，验证 Spring Boot 已原生加载其中配置
        if (Files.exists(Path.of("../.env")) || Files.exists(Path.of(".env"))) {
            assertFalse(environment.getProperty("minishop.ai.api-url", "").isBlank(), ".env 中 MINISHOP_AI_API_URL 应已加载");
            assertFalse(environment.getProperty("minishop.ai.api-key", "").isBlank(), ".env 中 MINISHOP_AI_API_KEY 应已加载");
            assertFalse(environment.getProperty("minishop.ai.model", "").isBlank(), ".env 中 MINISHOP_AI_MODEL 应已加载");
        }
    }
}
