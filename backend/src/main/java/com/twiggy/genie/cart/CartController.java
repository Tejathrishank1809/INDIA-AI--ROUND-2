package com.twiggy.genie.cart;

import com.twiggy.genie.security.JwtAuthenticationFilter.AuthUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
public class CartController {
    private final CartService service;
    public CartController(CartService service) { this.service = service; }
    public record AddRequest(@NotBlank String dishId, @Min(1) @Max(20) int quantity) {}
    public record QuantityRequest(@Min(1) @Max(20) int quantity) {}

    @GetMapping public CartService.CartResponse view(@AuthenticationPrincipal AuthUser user) { return service.view(user.id()); }
    @PostMapping("/items") public CartService.CartResponse add(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody AddRequest r) { return service.add(user.id(), r.dishId(), r.quantity()); }
    @PutMapping("/items/{itemId}") public CartService.CartResponse update(@AuthenticationPrincipal AuthUser user, @PathVariable Long itemId, @Valid @RequestBody QuantityRequest r) { return service.update(user.id(), itemId, r.quantity()); }
    @DeleteMapping("/items/{itemId}") public CartService.CartResponse remove(@AuthenticationPrincipal AuthUser user, @PathVariable Long itemId) { return service.remove(user.id(), itemId); }
    @DeleteMapping public CartService.CartResponse clear(@AuthenticationPrincipal AuthUser user) { return service.clear(user.id()); }
}
