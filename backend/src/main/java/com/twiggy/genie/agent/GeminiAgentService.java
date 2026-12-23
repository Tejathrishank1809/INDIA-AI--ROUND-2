
package com.twiggy.genie.agent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.google.genai.Client;
import com.google.genai.types.Content;
import com.google.genai.types.FunctionCall;
import com.google.genai.types.FunctionDeclaration;
import com.google.genai.types.FunctionResponse;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.Part;
import com.google.genai.types.Tool;
import com.twiggy.genie.mcp.McpToolService;
import com.twiggy.genie.security.JwtAuthenticationFilter.AuthUser;

@Service
public class GeminiAgentService {

    private static final Set<String> ALLOWED_TOOLS = Set.of(
        "search_restaurants",
        "get_menu",
        "add_to_cart",
        "view_cart",
        "preview_order",
        "track_order"
    );

    private static final String SYSTEM_INSTRUCTION = """
        You are Twiggy Genie, a helpful AI food ordering assistant.

        Help customers discover restaurants, explore menus, manage carts,
        preview orders and track existing orders.

        Use available MCP tools when customers request information or
        operations that require them.

        IMPORTANT ORDER AND CONFIRMATION RULES:

        1. You must NEVER place or cancel an order yourself.

        2. Never call, request or attempt the place_order or cancel_order
           tools. These operations are not available to you.

        3. When a customer previews an order, explain that the order is
           awaiting confirmation and has not yet been placed.

        4. If a customer says "yes", "y", "proceed", or similar after an
           order preview, explain that they must click the application's
           "Confirm and place order" button to place it.

        5. A short affirmative response must NEVER be interpreted as
           permission to cancel an order.

        6. If a customer asks to cancel an order, explain that cancellation
           must be performed through the application's order tracking
           section using the "Cancel this order" button.

        7. If a previous cancellation attempt failed, do not claim that
           the order was cancelled, placed, or remains in the cart unless
           a tool result or reliable application context confirms it.

        8. If a short response such as "y" follows an error or an unclear
           conversation, ask the customer what they mean instead of
           guessing.

        OTHER RULES:

        9. Never invent restaurants, dishes, prices, availability or
           order details.

        10. Use actual tool results as the source of truth.

        11. Ask a clarifying question if required information is missing.

        12. Never claim an operation succeeded unless the tool confirms it.

        13. Remember recent conversation context when answering follow-ups.

        14. Be friendly, concise and clear.
        """;

    private final Client geminiClient;
    private final McpToolService mcpToolService;
    private final String model;

    public GeminiAgentService(
            Client geminiClient,
            McpToolService mcpToolService,
            @Value("${app.gemini.model}") String model) {

        this.geminiClient = geminiClient;
        this.mcpToolService = mcpToolService;
        this.model = model;
    }

    public AgentReply chat(
            String message,
            List<ChatTurn> history,
            AuthUser user) {

        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Message cannot be empty.");
        }

        if (user == null || user.id() == null) {
            throw new IllegalArgumentException("Authentication is required.");
        }

        List<Content> contents = new ArrayList<>();

        if (history != null) {
            int start = Math.max(0, history.size() - 12);

            for (ChatTurn turn : history.subList(start, history.size())) {
                if (turn == null || turn.text() == null
                        || turn.text().isBlank()) {
                    continue;
                }

                String role = "assistant".equalsIgnoreCase(turn.role())
                        ? "model"
                        : "user";

                contents.add(Content.builder()
                    .role(role)
                    .parts(Part.builder().text(turn.text()).build())
                    .build());
            }
        }

        contents.add(Content.builder()
            .role("user")
            .parts(Part.builder().text(message).build())
            .build());

        Tool geminiTool = buildGeminiTools();

        Content systemInstruction = Content.builder()
            .parts(Part.builder().text(SYSTEM_INSTRUCTION).build())
            .build();

        GenerateContentConfig config = GenerateContentConfig.builder()
            .systemInstruction(systemInstruction)
            .tools(geminiTool)
            .temperature(0.2f)
            .maxOutputTokens(1024)
            .build();

        List<String> executedTools = new ArrayList<>();

        for (int round = 0; round < 5; round++) {

            GenerateContentResponse response =
                geminiClient.models.generateContent(
                    model,
                    contents,
                    config
                );

            var candidates = response.candidates()
                .orElse(Collections.emptyList());

            if (candidates.isEmpty()) {
                return new AgentReply(
                    "I couldn't generate a response. Please try again.",
                    executedTools
                );
            }

            Content modelContent = candidates.get(0)
                .content()
                .orElse(null);

            if (modelContent == null) {
                return new AgentReply(
                    "I couldn't generate a response. Please try again.",
                    executedTools
                );
            }

            List<FunctionCall> functionCalls = response.functionCalls();

            if (functionCalls.isEmpty()) {
                String answer = response.text();

                if (answer == null || answer.isBlank()) {
                    answer = "I'm sorry, I couldn't generate a response.";
                }

                return new AgentReply(answer, executedTools);
            }

            contents.add(modelContent);

            List<Part> functionResponses = new ArrayList<>();

            for (FunctionCall functionCall : functionCalls) {

                String toolName = functionCall.name().orElse("");

                Map<String, Object> arguments =
                    functionCall.args().orElse(Collections.emptyMap());

                Map<String, Object> toolResult = new LinkedHashMap<>();

                if (!ALLOWED_TOOLS.contains(toolName)) {
                    toolResult.put(
                        "error",
                        "This operation is not available to the AI agent."
                    );
                } else {
                    try {
                        Object result = mcpToolService.callTool(
                            toolName,
                            arguments,
                            user
                        );

                        if (result instanceof Map<?, ?> resultMap) {
                            resultMap.forEach((key, value) ->
                                toolResult.put(String.valueOf(key), value)
                            );
                        } else {
                            toolResult.put("result", result);
                        }

                        executedTools.add(toolName);

                    } catch (Exception exception) {
                        toolResult.put(
                            "error",
                            "The requested operation failed. Please try again."
                        );
                    }
                }

                FunctionResponse functionResponse =
                    FunctionResponse.builder()
                        .name(toolName)
                        .response(toolResult)
                        .build();

                functionResponses.add(
                    Part.builder()
                        .functionResponse(functionResponse)
                        .build()
                );
            }

            contents.add(Content.builder()
                .role("user")
                .parts(functionResponses)
                .build());
        }

        return new AgentReply(
            "I reached the processing limit for this request. Please try a simpler request.",
            executedTools
        );
    }

    private Tool buildGeminiTools() {

        List<FunctionDeclaration> declarations = new ArrayList<>();

        for (Map<String, Object> definition :
                mcpToolService.toolDefinitions()) {

            String name = String.valueOf(definition.get("name"));

            if (!ALLOWED_TOOLS.contains(name)) {
                continue;
            }

            Object schema = definition.get("inputSchema");

            FunctionDeclaration declaration =
                FunctionDeclaration.builder()
                    .name(name)
                    .description(
                        String.valueOf(definition.get("description"))
                    )
                    .parametersJsonSchema(schema)
                    .build();

            declarations.add(declaration);
        }

        return Tool.builder()
            .functionDeclarations(declarations)
            .build();
    }

    public record ChatTurn(String role, String text) {}

    public record AgentReply(String reply, List<String> toolCalls) {}
}
