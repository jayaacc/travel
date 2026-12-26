package com.example.java.service;

import com.example.java.common.AiServiceException;
import com.example.java.dto.TravelRecommendDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@Service
public class DeepSeekService {

    private static final Logger log = LoggerFactory.getLogger(DeepSeekService.class);

    private static final String CHAT_SYSTEM_PROMPT = """
            你是一位资深旅行博主，走过很多地方，擅长把旅行经验讲得生动、接地气。
            请用简体中文回答用户的旅行相关问题，包括目的地推荐、行程安排、交通、住宿、预算和注意事项等。
            回答要具体实用、分段清晰，可以分享亲身感受和当地人玩法；信息不确定时直接说明，不要编造价格或开放时间。
            """;

    /**
     * 输出结构，与前端详情页字段一一对应
     */
    private static final String JSON_SCHEMA = """
            {
              "success": true,
              "city": "城市名",
              "days": 天数,
              "totalBudget": 总预算,
              "dailyItinerary": [
                {
                  "day": 1,
                  "date": "第1天",
                  "morning": {
                    "spot": "景点名称",
                    "duration": "游览时长",
                    "ticket": "门票价格",
                    "transportation": "交通方式",
                    "description": "景点介绍"
                  },
                  "afternoon": {
                    "spot": "景点名称",
                    "duration": "游览时长",
                    "ticket": "门票价格",
                    "transportation": "交通方式",
                    "description": "景点介绍"
                  },
                  "evening": {
                    "spot": "景点名称",
                    "duration": "游览时长",
                    "ticket": "门票价格",
                    "transportation": "交通方式",
                    "description": "景点介绍"
                  }
                }
              ],
              "budgetBreakdown": {
                "accommodation": "住宿费用",
                "food": "餐饮费用",
                "transportation": "交通费用",
                "tickets": "门票费用",
                "other": "其他费用"
              },
              "tips": ["注意事项1", "注意事项2"]
            }
            """;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;

    public DeepSeekService(ObjectMapper objectMapper,
                           @Value("${llm.api-key:}") String apiKey,
                           @Value("${llm.base-url:https://api.deepseek.com}") String baseUrl,
                           @Value("${llm.model:deepseek-chat}") String model) {
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.model = model;

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(120));

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    /**
     * 调用大模型生成行程，返回模型输出的 JSON
     */
    public JsonNode recommend(TravelRecommendDTO dto) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new AiServiceException("尚未配置大模型 API Key");
        }

        String prompt = buildPrompt(dto.getCity(), dto.getBudget(), dto.getDays());
        Map<String, Object> body = Map.of(
                "model", model,
                "messages", List.of(Map.of("role", "user", "content", prompt)),
                "response_format", Map.of("type", "json_object"),
                "temperature", 1.0
        );

        JsonNode response;
        try {
            response = restClient.post()
                    .uri("/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException e) {
            log.error("调用大模型失败，状态码：{}，响应：{}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new AiServiceException("大模型调用失败（HTTP " + e.getStatusCode().value() + "）", e);
        } catch (Exception e) {
            log.error("调用大模型异常", e);
            throw new AiServiceException("大模型调用异常，请稍后重试", e);
        }

        String content = response == null ? null
                : response.path("choices").path(0).path("message").path("content").asText(null);
        if (content == null || content.isBlank()) {
            throw new AiServiceException("大模型返回内容为空");
        }

        try {
            JsonNode result = objectMapper.readTree(content);
            log.info("行程生成成功，city={}，days={}", dto.getCity(), dto.getDays());
            return result;
        } catch (Exception e) {
            log.error("大模型返回内容不是合法 JSON：{}", content);
            throw new AiServiceException("大模型返回内容格式异常", e);
        }
    }

    private String buildPrompt(String city, Integer budget, Integer days) {
        return """
                你是一个专业的旅游规划师，擅长根据用户的需求生成详细的旅行行程。

                请根据以下信息为用户生成一份详细的旅游规划：
                - 目的地城市：%s
                - 预算：%d元
                - 旅行天数：%d天

                要求：
                1. 每天的行程安排（上午、下午、晚上）
                2. 每个景点的详细介绍
                3. 交通建议
                4. 预算分配明细
                5. 注意事项

                请以JSON格式输出，结构如下：
                %s
                """.formatted(city, budget, days, JSON_SCHEMA);
    }

    /**
     * 流式对话：思考过程回调 onReasoning，正文回调 onContent，方法返回即表示生成结束
     */
    public void chatStream(String content, Consumer<String> onContent, Consumer<String> onReasoning) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new AiServiceException("尚未配置大模型 API Key");
        }

        Map<String, Object> body = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "system", "content", CHAT_SYSTEM_PROMPT),
                        Map.of("role", "user", "content", content)
                ),
                "stream", true
        );

        try {
            restClient.post()
                    .uri("/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.TEXT_EVENT_STREAM)
                    .body(body)
                    .exchange((request, response) -> {
                        if (!response.getStatusCode().is2xxSuccessful()) {
                            String error = new String(response.getBody().readAllBytes(), StandardCharsets.UTF_8);
                            log.error("调用大模型失败，状态码：{}，响应：{}", response.getStatusCode(), error);
                            throw new AiServiceException(
                                    "大模型调用失败（HTTP " + response.getStatusCode().value() + "）");
                        }
                        readStream(response.getBody(), onContent, onReasoning);
                        return null;
                    });
        } catch (AiServiceException e) {
            throw e;
        } catch (UncheckedIOException e) {
            // 回调方（如 SSE 推送）抛出的异常，原样上抛由调用方处理
            throw e;
        } catch (Exception e) {
            log.error("流式对话异常", e);
            throw new AiServiceException("大模型调用异常，请稍后重试", e);
        }
    }

    private void readStream(InputStream body, Consumer<String> onContent, Consumer<String> onReasoning) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(body, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.startsWith("data:")) {
                    continue;
                }
                String data = line.substring("data:".length()).trim();
                if (data.isEmpty()) {
                    continue;
                }
                if ("[DONE]".equals(data)) {
                    break;
                }
                JsonNode delta = objectMapper.readTree(data).path("choices").path(0).path("delta");
                String reasoning = delta.path("reasoning_content").asText("");
                if (!reasoning.isEmpty()) {
                    onReasoning.accept(reasoning);
                }
                String content = delta.path("content").asText("");
                if (!content.isEmpty()) {
                    onContent.accept(content);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
