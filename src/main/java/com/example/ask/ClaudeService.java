package com.example.ask;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class ClaudeService {

    private static final Logger log = LoggerFactory.getLogger(ClaudeService.class);
    private static final int MAX_STEPS = 5; // safety limit for the tool loop

    private static final Map<String, Object> ORDER_TOOL = Map.of(
            "name", "get_order_status",
            "description", "Get the current status of a customer order by its order ID.",
            "input_schema", Map.of(
                    "type", "object",
                    "properties", Map.of(
                            "order_id", Map.of("type", "string", "description", "The order ID, e.g. 1001")
                    ),
                    "required", List.of("order_id")
            )
    );

    private static final Map<String, Object> CANCEL_TOOL = Map.of(
            "name", "cancel_order",
            "description", "Cancel a customer order by its order ID. Only call this when the customer clearly asks to cancel.",
            "input_schema", Map.of(
                    "type", "object",
                    "properties", Map.of(
                            "order_id", Map.of("type", "string", "description", "The order ID, e.g. 1002")
                    ),
                    "required", List.of("order_id")
            )
    );

    private final RestClient client;
    private final OrderService orderService;
    private final String model;
    private final int maxTokens;

    public ClaudeService(@Value("${anthropic.api-key}") String apiKey,
                         @Value("${anthropic.model}") String model,
                         @Value("${anthropic.max-tokens}") int maxTokens,
                         OrderService orderService) {
        this.model = model;
        this.maxTokens = maxTokens;
        this.orderService = orderService;
        this.client = RestClient.builder()
                .baseUrl("https://api.anthropic.com")
                .defaultHeader("x-api-key", apiKey)
                .defaultHeader("anthropic-version", "2023-06-01")
                .defaultHeader("content-type", "application/json")
                .build();
    }

    public String ask(String question) {
        long start = System.currentTimeMillis();
        int inTokens = 0, outTokens = 0;

        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "user", "content", question));

        for (int step = 0; step < MAX_STEPS; step++) {
            JsonNode response = call(messages);
            inTokens += response.path("usage").path("input_tokens").asInt();
            outTokens += response.path("usage").path("output_tokens").asInt();

            JsonNode content = response.path("content");

            if (!"tool_use".equals(response.path("stop_reason").asText())) {
                log.info("claude done: {} ms, steps={}, input_tokens={}, output_tokens={}",
                        System.currentTimeMillis() - start, step + 1, inTokens, outTokens);
                return content.path(0).path("text").asText();
            }

            // 1. Add Claude's tool request to the conversation
            messages.add(Map.of("role", "assistant", "content", content));

            // 2. Run each requested tool and send the results back
            List<Map<String, Object>> results = new ArrayList<>();
            for (JsonNode block : content) {
                if (!"tool_use".equals(block.path("type").asText())) continue;
                results.add(runTool(block));
            }
            messages.add(Map.of("role", "user", "content", results));
        }
        return "Sorry, I could not finish this request.";
    }

    /** Plain call with no tools: used by RAG. */
    public String complete(String system, String userMessage) {
        long start = System.currentTimeMillis();
        Map<String, Object> body = Map.of(
                "model", model,
                "max_tokens", maxTokens,
                "system", system,
                "messages", List.of(Map.of("role", "user", "content", userMessage))
        );
        JsonNode response = client.post().uri("/v1/messages").body(body).retrieve().body(JsonNode.class);
        JsonNode usage = response.path("usage");
        log.info("claude complete: {} ms, input_tokens={}, output_tokens={}",
                System.currentTimeMillis() - start,
                usage.path("input_tokens").asInt(), usage.path("output_tokens").asInt());
        return response.path("content").path(0).path("text").asText();
    }

    private JsonNode call(List<Map<String, Object>> messages) {
        Map<String, Object> body = Map.of(
                "model", model,
                "max_tokens", maxTokens,
                "system", "You are a customer support assistant. Use the tools when you need order data. Only cancel an order if the customer explicitly asks. If a tool says an action is not allowed, explain why. Answer briefly.",
                "tools", List.of(ORDER_TOOL, CANCEL_TOOL),
                "messages", messages
        );
        return client.post().uri("/v1/messages").body(body).retrieve().body(JsonNode.class);
    }

    private Map<String, Object> runTool(JsonNode toolUse) {
        String name = toolUse.path("name").asText();
        String id = toolUse.path("id").asText();
        log.info("tool call: {} {}", name, toolUse.path("input"));

        String orderId = toolUse.path("input").path("order_id").asText();

        if ("get_order_status".equals(name)) {
            return Map.of("type", "tool_result", "tool_use_id", id, "content", orderService.getStatus(orderId));
        }
        if ("cancel_order".equals(name)) {
            return Map.of("type", "tool_result", "tool_use_id", id, "content", orderService.cancel(orderId));
        }
        return Map.of("type", "tool_result", "tool_use_id", id,
                "content", "Unknown tool: " + name, "is_error", true);
    }
}
