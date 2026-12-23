package com.twiggy.genie.order;

import com.twiggy.genie.cart.*;
import com.twiggy.genie.user.User;
import com.twiggy.genie.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class OrderService {
    private static final BigDecimal HARD_LIMIT = new BigDecimal("2000.00");
    private final CartRepository carts;
    private final UserRepository users;
    private final CustomerOrderRepository orders;
    public OrderService(CartRepository carts, UserRepository users, CustomerOrderRepository orders) {
        this.carts = carts; this.users = users; this.orders = orders;
    }

    public record OrderLine(String dishId, String dishName, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {}
    public record OrderView(Long orderId, String confirmationId, String status, String restaurantName,
                            List<OrderLine> items, BigDecimal total, Instant createdAt, Instant updatedAt) {}
    public record PreviewResponse(String message, String confirmationId, OrderView order, boolean requiresExplicitConfirmation) {}

    public PreviewResponse preview(Long userId) {
        User user = users.findById(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        Cart cart = carts.findByUser_Id(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Your cart is empty"));
        if (cart.getItems().isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Your cart is empty");
        BigDecimal total = cart.getItems().stream().map(i -> i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity()))).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal budget = user.getDefaultBudget() == null ? HARD_LIMIT : user.getDefaultBudget().min(HARD_LIMIT);
        if (total.compareTo(HARD_LIMIT) > 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order exceeds the platform limit of Rs. 2000");
        if (total.compareTo(budget) > 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order exceeds your saved budget of Rs. " + budget);
        var firstDish = cart.getItems().get(0).getDish();
        CustomerOrder order = new CustomerOrder();
        order.setConfirmationId(UUID.randomUUID().toString()); order.setUser(user);
        order.setRestaurantId(firstDish.getRestaurant().getId()); order.setRestaurantName(firstDish.getRestaurant().getName());
        order.setTotal(total); order.setStatus("AWAITING_CONFIRMATION"); order.setCreatedAt(Instant.now());
        for (CartItem ci : cart.getItems()) {
            CustomerOrderItem oi = new CustomerOrderItem(); oi.setOrder(order); oi.setDishId(ci.getDish().getId());
            oi.setDishName(ci.getDish().getName()); oi.setQuantity(ci.getQuantity()); oi.setUnitPrice(ci.getUnitPrice());
            oi.setLineTotal(ci.getUnitPrice().multiply(BigDecimal.valueOf(ci.getQuantity()))); order.getItems().add(oi);
        }
        order = orders.saveAndFlush(order);
        return new PreviewResponse("Review this order and explicitly confirm before placing it.", order.getConfirmationId(), view(order), true);
    }

    public OrderView place(Long userId, String confirmationId, boolean confirm) {
        if (!confirm) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Explicit confirmation is required");
        CustomerOrder order = orders.findByConfirmationIdAndUser_Id(confirmationId, userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order preview not found for this user"));
        if (!"AWAITING_CONFIRMATION".equals(order.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT, "This order preview has already been used or cancelled");
        order.setStatus("PLACED"); order.setUpdatedAt(Instant.now());
        carts.findByUser_Id(userId).ifPresent(c -> c.getItems().clear());
        return view(orders.saveAndFlush(order));
    }

    public OrderView track(Long userId, Long orderId) {
        return view(orders.findByIdAndUser_Id(orderId, userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found")));
    }

    public List<OrderView> history(Long userId) { return orders.findAllByUser_IdOrderByCreatedAtDesc(userId).stream().map(this::view).toList(); }

    public OrderView cancel(Long userId, Long orderId) {
        CustomerOrder order = orders.findByIdAndUser_Id(orderId, userId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        if (!"PLACED".equals(order.getStatus()) && !"AWAITING_CONFIRMATION".equals(order.getStatus()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This order cannot be cancelled");
        order.setStatus("CANCELLED"); order.setUpdatedAt(Instant.now()); return view(orders.save(order));
    }

    private OrderView view(CustomerOrder o) {
        List<OrderLine> lines = o.getItems().stream().map(i -> new OrderLine(i.getDishId(), i.getDishName(), i.getQuantity(), i.getUnitPrice(), i.getLineTotal())).toList();
        return new OrderView(o.getId(), o.getConfirmationId(), o.getStatus(), o.getRestaurantName(), lines, o.getTotal(), o.getCreatedAt(), o.getUpdatedAt());
    }
}
