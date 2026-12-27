package com.campus.activity.service;

import com.campus.activity.config.ChatEcnuProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;

@Component
public class ChatEcnuClient implements ChatEcnuGateway {
    private final ChatEcnuProperties properties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public ChatEcnuClient(ChatEcnuProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        int timeout = Math.max(1, properties.getTimeoutSeconds());
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(timeout));
        requestFactory.setReadTimeout(Duration.ofSeconds(timeout));
        this.restClient = RestClient.builder()
                .baseUrl(trimTrailingSlash(properties.getBaseUrl()))
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public boolean isConfigured() {
        return properties.isConfigured();
    }

    @Override
    public String completeJson(String systemPrompt, String userPrompt, ObjectNode responseSchema) {
        if (!properties.isConfigured()) throw new ChatEcnuException("ChatECNU 尚未配置");

        ObjectNode request = objectMapper.createObjectNode();
        request.put("model", properties.getModel());
        request.put("stream", false);
        request.put("temperature", 0.2);
        request.put("max_tokens", 1200);

        ArrayNode messages = request.putArray("messages");
        messages.addObject().put("role", "system").put("content", systemPrompt);
        messages.addObject().put("role", "user").put("content", userPrompt);

        ObjectNode responseFormat = request.putObject("response_format");
        responseFormat.put("type", "json_schema");
        ObjectNode jsonSchema = responseFormat.putObject("json_schema");
        jsonSchema.put("name", "campus_activity_recommendations");
        jsonSchema.set("schema", responseSchema);

        return send(request);
    }

    public String recognize(String prompt, String image, String model) {
        ObjectNode request = objectMapper.createObjectNode();
        request.put("model", model.isBlank() ? properties.getModel() : model);
        request.put("stream", false).put("max_tokens", 6000);
        ArrayNode messages = request.putArray("messages");
        messages.addObject().put("role","system").put("content",prompt);
        ArrayNode parts = messages.addObject().put("role","user").putArray("content");
        parts.addObject().put("type","text").put("text","识别截图并仅返回 JSON");
        parts.addObject().put("type","image_url").putObject("image_url").put("url",image);
        return send(request);
    }

    private String send(ObjectNode request) {
        try {
            JsonNode response = restClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiKey().trim())
                    .body(request)
                    .exchange((clientRequest, clientResponse) -> {
                        if (!clientResponse.getStatusCode().is2xxSuccessful()) {
                            throw new ChatEcnuException("ChatECNU 返回 HTTP " + clientResponse.getStatusCode().value());
                        }
                        try (InputStream body = clientResponse.getBody()) {
                            return objectMapper.readTree(body);
                        } catch (IOException exception) {
                            throw new ChatEcnuException("无法解析 ChatECNU 响应", exception);
                        }
                    });
            JsonNode content = response == null ? null
                    : response.path("choices").path(0).path("message").path("content");
            if (content == null || !content.isTextual() || content.asText().isBlank()) {
                throw new ChatEcnuException("ChatECNU 未返回有效内容");
            }
            return content.asText();
        } catch (ChatEcnuException exception) {
            throw exception;
        } catch (RestClientException exception) {
            throw new ChatEcnuException("无法连接 ChatECNU", exception);
        }
    }

    private String trimTrailingSlash(String value) {
        return value == null ? "" : value.trim().replaceAll("/+$", "");
    }
}
