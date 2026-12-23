
package com.twiggy.genie.agent;

import com.twiggy.genie.security.JwtAuthenticationFilter.AuthUser;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/agent")
public class AgentController {

    private final GeminiAgentService agentService;

    public AgentController(GeminiAgentService agentService) {
        this.agentService = agentService;
    }

    @PostMapping("/chat")
    public ResponseEntity<?> chat(
            @RequestBody ChatRequest request,
            @AuthenticationPrincipal AuthUser user) {

        if (request.message() == null ||
                request.message().isBlank()) {

            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Message cannot be empty"));
        }

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Authentication required"));
        }

        try {
            GeminiAgentService.AgentReply result =
                    agentService.chat(
                            request.message(),
                            request.history() == null
                                    ? List.of()
                                    : request.history(),
                            user
                    );

            return ResponseEntity.ok(Map.of(
                    "reply", result.reply(),
                    "toolCalls", result.toolCalls()
            ));

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));

        } catch (Exception e) {

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Agent request failed"));
        }
    }

    public record ChatRequest(
            String message,
            List<GeminiAgentService.ChatTurn> history
    ) {}
}
