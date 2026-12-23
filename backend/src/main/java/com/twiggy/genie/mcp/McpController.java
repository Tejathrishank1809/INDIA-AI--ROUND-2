package com.twiggy.genie.mcp;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.twiggy.genie.security.JwtAuthenticationFilter.AuthUser;

import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
public class McpController {

    private final McpToolService tools;
    private final ObjectMapper mapper;

    public McpController(
            McpToolService tools,
            ObjectMapper mapper) {

        this.tools = tools;
        this.mapper = mapper;
    }

    @PostMapping(
            path = "/mcp",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public Map<String, Object> handle(
            @RequestBody Map<String, Object> request,
            @AuthenticationPrincipal AuthUser user) {

        Object id = request.get("id");

        String method =
                String.valueOf(request.get("method"));

        Map<String, Object> params =
                asMap(request.get("params"));

        if ("initialize".equals(method)) {

            return rpc(id, Map.of(
                    "protocolVersion", "2025-03-26",
                    "capabilities", Map.of(
                            "tools", Map.of()
                    ),
                    "serverInfo", Map.of(
                            "name", "twiggy-genie",
                            "version", "1.0.0"
                    )
            ));
        }

        if ("ping".equals(method) ||
                "notifications/initialized".equals(method)) {

            return rpc(id, Map.of());
        }

        if ("tools/list".equals(method)) {

            return rpc(id, Map.of(
                    "tools", Map.of(
                            "tools", tools.toolDefinitions()
                    )
            ));
        }

        if ("tools/call".equals(method)) {

            String name =
                    String.valueOf(params.get("name"));

            Map<String, Object> args =
                    asMap(params.get("arguments"));

            try {

                Object result =
                        tools.callTool(name, args, user);

                return rpc(id, Map.of(
                        "content", List.of(
                                Map.of(
                                        "type", "text",
                                        "text", json(result)
                                )
                        ),
                        "isError", false
                ));

            } catch (Exception ex) {

                return rpc(id, Map.of(
                        "content", List.of(
                                Map.of(
                                        "type", "text",
                                        "text", safeMessage(ex)
                                )
                        ),
                        "isError", true
                ));
            }
        }

        return Map.of(
                "jsonrpc", "2.0",
                "id", id == null ? "" : id,
                "error", Map.of(
                        "code", -32601,
                        "message", "Method not found: " + method
                )
        );
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object value) {

        return value instanceof Map<?, ?>
                ? (Map<String, Object>) value
                : Map.of();
    }

    private Map<String, Object> rpc(
            Object id,
            Object result) {

        Map<String, Object> response =
                new LinkedHashMap<>();

        response.put("jsonrpc", "2.0");

        if (id != null) {
            response.put("id", id);
        }

        response.put("result", result);

        return response;
    }

    private String json(Object value) {

        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            return String.valueOf(value);
        }
    }

    private String safeMessage(Exception ex) {

        return ex.getMessage() == null
                ? "Tool execution failed"
                : ex.getMessage();
    }
}