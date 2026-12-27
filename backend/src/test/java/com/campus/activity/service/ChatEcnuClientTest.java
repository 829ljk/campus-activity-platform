package com.campus.activity.service;

import com.campus.activity.config.ChatEcnuProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ChatEcnuClientTest {
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void postsOpenAiCompatibleStructuredRequestWithBearerToken() throws Exception {
        AtomicReference<String> authorization = new AtomicReference<>();
        AtomicReference<String> requestBody = new AtomicReference<>();
        HttpServer server = startServer(200, authorization, requestBody);
        try {
            ChatEcnuClient client = client(server);
            ObjectNode schema = objectMapper.createObjectNode();
            schema.put("type", "object");

            String content = client.completeJson("system prompt", "student preference", schema);

            assertEquals("{\"summary\":\"ok\",\"recommendations\":[]}", content);
            assertEquals("Bearer test-token", authorization.get());
            JsonNode request = objectMapper.readTree(requestBody.get());
            assertEquals("ecnu-plus", request.path("model").asText());
            assertEquals(false, request.path("stream").asBoolean());
            assertEquals("system prompt", request.path("messages").path(0).path("content").asText());
            assertEquals("student preference", request.path("messages").path(1).path("content").asText());
            assertEquals("json_schema", request.path("response_format").path("type").asText());
            assertEquals("object", request.path("response_format").path("json_schema")
                    .path("schema").path("type").asText());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void sendsScreenshotToSelectedVisionModel() throws Exception {
        AtomicReference<String> body = new AtomicReference<>();
        HttpServer server = startServer(200, new AtomicReference<>(), body);
        try {
            String image = "data:image/png;base64,iVBORw0KGgo=";
            client(server).recognize("prompt",image,"vision-test");
            JsonNode request = objectMapper.readTree(body.get());
            assertEquals("vision-test",request.path("model").asText());
            assertEquals(image,request.at("/messages/1/content/1/image_url/url").asText());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void reportsHttpErrorsWithoutLeakingResponseBody() throws Exception {
        HttpServer server = startServer(401, new AtomicReference<>(), new AtomicReference<>());
        try {
            ChatEcnuException exception = assertThrows(ChatEcnuException.class,
                    () -> client(server).completeJson("system", "user", objectMapper.createObjectNode()));

            assertEquals("ChatECNU 返回 HTTP 401", exception.getMessage());
        } finally {
            server.stop(0);
        }
    }

    private ChatEcnuClient client(HttpServer server) {
        ChatEcnuProperties properties = new ChatEcnuProperties();
        properties.setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort() + "/open/api/v1/");
        properties.setApiKey("test-token");
        properties.setModel("ecnu-plus");
        properties.setTimeoutSeconds(5);
        return new ChatEcnuClient(properties, objectMapper);
    }

    private HttpServer startServer(int status, AtomicReference<String> authorization,
                                   AtomicReference<String> requestBody) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/open/api/v1/chat/completions", exchange -> {
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] response;
            if (status == 200) {
                ObjectNode root = objectMapper.createObjectNode();
                root.putArray("choices").addObject().putObject("message")
                        .put("content", "{\"summary\":\"ok\",\"recommendations\":[]}");
                response = objectMapper.writeValueAsBytes(root);
            } else {
                response = "{\"error\":{\"message\":\"invalid token\"}}".getBytes(StandardCharsets.UTF_8);
            }
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
        return server;
    }
}
