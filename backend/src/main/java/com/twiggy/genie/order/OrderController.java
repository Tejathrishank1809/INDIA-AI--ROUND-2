package com.twiggy.genie.order;

import com.twiggy.genie.security.JwtAuthenticationFilter.AuthUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService service;
    public OrderController(OrderService service) { this.service = service; }
    public record PlaceRequest(@NotBlank String confirmationId, boolean confirm) {}
    @PostMapping("/preview") public OrderService.PreviewResponse preview(@AuthenticationPrincipal AuthUser user) { return service.preview(user.id()); }
    @PostMapping public OrderService.OrderView place(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody PlaceRequest r) { return service.place(user.id(), r.confirmationId(), r.confirm()); }
    @GetMapping public List<OrderService.OrderView> history(@AuthenticationPrincipal AuthUser user) { return service.history(user.id()); }
    @GetMapping("/{orderId}") public OrderService.OrderView track(@AuthenticationPrincipal AuthUser user, @PathVariable Long orderId) { return service.track(user.id(), orderId); }
    @PostMapping("/{orderId}/cancel") public OrderService.OrderView cancel(@AuthenticationPrincipal AuthUser user, @PathVariable Long orderId) { return service.cancel(user.id(), orderId); }
}
