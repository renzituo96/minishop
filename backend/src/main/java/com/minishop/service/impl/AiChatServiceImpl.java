package com.minishop.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.minishop.dto.AiChatDTO;
import com.minishop.service.AiChatService;
import com.minishop.vo.AiChatVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiChatServiceImpl implements AiChatService {

    private static final String SYSTEM_PROMPT =
            "你是 MiniShop 品质电商平台的 AI 智能客服助手，语气亲切专业、回答简洁实用。"
                    + "你可以解答商品选购、优惠券领用、下单支付、物流配送、7天无理由售后退款及商家入驻等问题。";

    static final String FALLBACK_REPLY =
            "当前 AI 客服咨询人数较多或上游服务暂时繁忙，请稍后再试。您也可以直接浏览商品详情、领券中心或前往会员中心自助处理订单与售后服务。";

    private static final Pattern THINK_TAG_PATTERN = Pattern.compile("(?s)<think>.*?</think>");

    private final ObjectMapper objectMapper;

    @Value("${minishop.ai.api-url:}")
    private String apiUrl;

    @Value("${minishop.ai.api-key:}")
    private String apiKey;

    @Value("${minishop.ai.model:}")
    private String model;

    @Value("${minishop.ai.connect-timeout-ms:5000}")
    private int connectTimeoutMs;

    @Value("${minishop.ai.read-timeout-ms:25000}")
    private int readTimeoutMs;

    @Value("${minishop.ai.max-retries:1}")
    private int maxRetries = 1;

    @Override
    public AiChatVO chat(AiChatDTO dto) {
        String resolvedUrl = resolveChatCompletionsUrl(apiUrl);
        String resolvedKey = normalizeConfigValue(apiKey);
        String resolvedModel = normalizeConfigValue(model);
        if (!StringUtils.hasText(resolvedUrl) || !StringUtils.hasText(resolvedKey)) {
            return new AiChatVO(
                    "AI 智能客服尚未配置接口地址或 API Key。请在项目根目录 .env 中配置 MINISHOP_AI_API_URL、MINISHOP_AI_API_KEY、MINISHOP_AI_MODEL 后重启后端即可使用。",
                    false
            );
        }

        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", SYSTEM_PROMPT));

        List<AiChatDTO.MessageItem> history = dto.getHistory();
        if (history != null && !history.isEmpty()) {
            int start = Math.max(0, history.size() - 10);
            for (int i = start; i < history.size(); i++) {
                AiChatDTO.MessageItem item = history.get(i);
                if (item != null && StringUtils.hasText(item.getRole()) && StringUtils.hasText(item.getContent())) {
                    messages.add(Map.of("role", item.getRole().trim(), "content", item.getContent().trim()));
                }
            }
        }
        messages.add(Map.of("role", "user", "content", dto.getMessage().trim()));

        Map<String, Object> payload = new LinkedHashMap<>();
        if (StringUtils.hasText(resolvedModel)) {
            payload.put("model", resolvedModel);
        }
        payload.put("messages", messages);

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(Math.max(1000, connectTimeoutMs)));
        requestFactory.setReadTimeout(Duration.ofMillis(Math.max(3000, readTimeoutMs)));
        RestClient client = RestClient.builder()
                .requestFactory(requestFactory)
                .build();

        int attempts = Math.max(1, Math.min(maxRetries, 3) + 1);
        for (int attempt = 1; attempt <= attempts; attempt++) {
            try {
                String rawResponse = client.post()
                        .uri(resolvedUrl)
                        .header("Authorization", "Bearer " + resolvedKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(payload)
                        .retrieve()
                        .body(String.class);

                String reply = extractReplyText(rawResponse);
                if (!StringUtils.hasText(reply)) {
                    log.warn("AI 客服上游返回空内容，启用兜底回复");
                    return new AiChatVO(FALLBACK_REPLY, true);
                }
                return new AiChatVO(reply, true);
            } catch (RestClientResponseException ex) {
                int status = ex.getStatusCode().value();
                boolean retryable = status == 429 || status >= 500;
                if (retryable && attempt < attempts) {
                    log.warn("AI 客服上游返回瞬时异常 HTTP status={}，准备第 {} 次重试", status, attempt);
                    sleepQuietly(150L * attempt);
                    continue;
                }
                log.warn("AI 客服上游返回异常 HTTP 状态: status={}", status);
                return new AiChatVO(FALLBACK_REPLY, true);
            } catch (ResourceAccessException ex) {
                if (attempt < attempts) {
                    log.warn("AI 客服上游请求超时或网络异常，准备第 {} 次重试: {}", attempt, ex.getMessage());
                    sleepQuietly(150L * attempt);
                    continue;
                }
                log.warn("AI 客服上游请求超时或网络异常: {}", ex.getMessage());
                return new AiChatVO(FALLBACK_REPLY, true);
            } catch (Exception ex) {
                log.error("AI 客服调用失败，启用兜底回复", ex);
                return new AiChatVO(FALLBACK_REPLY, true);
            }
        }
        return new AiChatVO(FALLBACK_REPLY, true);
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    String extractReplyText(String rawResponse) {
        if (!StringUtils.hasText(rawResponse)) {
            return "";
        }
        try {
            JsonNode root = objectMapper.readTree(rawResponse);
            JsonNode choice0 = root.path("choices").path(0);
            JsonNode message = choice0.path("message");

            String content = extractContentNode(message.path("content"));
            String cleaned = stripThinkTags(content);
            if (StringUtils.hasText(cleaned)) {
                return cleaned;
            }
            // 兼容 qwen3 / DeepSeek 等推理模型仅返回 reasoning_content 或 legacy text 的场景
            String reasoning = stripThinkTags(message.path("reasoning_content").asText(""));
            if (StringUtils.hasText(reasoning)) {
                return reasoning;
            }
            return stripThinkTags(choice0.path("text").asText(""));
        } catch (Exception ex) {
            log.warn("AI 客服上游响应 JSON 解析失败: {}", ex.getMessage());
            return "";
        }
    }

    private String extractContentNode(JsonNode contentNode) {
        if (contentNode == null || contentNode.isMissingNode() || contentNode.isNull()) {
            return "";
        }
        if (contentNode.isTextual()) {
            return contentNode.asText("");
        }
        if (contentNode.isArray()) {
            StringBuilder sb = new StringBuilder();
            for (JsonNode part : contentNode) {
                String text = part.path("text").asText("");
                if (StringUtils.hasText(text)) {
                    if (!sb.isEmpty()) {
                        sb.append('\n');
                    }
                    sb.append(text.trim());
                }
            }
            return sb.toString();
        }
        return "";
    }

    private String stripThinkTags(String raw) {
        if (!StringUtils.hasText(raw)) {
            return "";
        }
        return THINK_TAG_PATTERN.matcher(raw).replaceAll("").trim();
    }

    String resolveChatCompletionsUrl(String rawUrl) {
        String normalized = normalizeConfigValue(rawUrl);
        if (!StringUtils.hasText(normalized)) {
            return "";
        }
        int queryIdx = normalized.indexOf('?');
        String basePart = queryIdx >= 0 ? normalized.substring(0, queryIdx) : normalized;
        String queryPart = queryIdx >= 0 ? normalized.substring(queryIdx) : "";

        String trimmedBase = stripTrailingSlashes(basePart);
        if (trimmedBase.toLowerCase(Locale.ROOT).endsWith("/chat/completions")) {
            return trimmedBase + queryPart;
        }
        return trimmedBase + "/chat/completions" + queryPart;
    }

    private String stripTrailingSlashes(String value) {
        int end = value.length();
        while (end > 0 && value.charAt(end - 1) == '/') {
            end--;
        }
        return value.substring(0, end);
    }

    private String normalizeConfigValue(String raw) {
        if (!StringUtils.hasText(raw)) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.length() >= 2
                && ((trimmed.startsWith("\"") && trimmed.endsWith("\""))
                || (trimmed.startsWith("'") && trimmed.endsWith("'")))) {
            return trimmed.substring(1, trimmed.length() - 1).trim();
        }
        return trimmed;
    }
}
