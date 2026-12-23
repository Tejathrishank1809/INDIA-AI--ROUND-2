package com.twiggy.genie.menu;

import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/dishes")
public class DishController {
    private final DishRepository dishes;
    public DishController(DishRepository dishes) { this.dishes = dishes; }

    @GetMapping
    public List<Dish> search(@RequestParam(required = false) String restaurantId,
                             @RequestParam(required = false) Boolean vegetarian,
                             @RequestParam(required = false) Boolean jainFriendly,
                             @RequestParam(required = false) BigDecimal maxPrice,
                             @RequestParam(required = false) String q) {
        return dishes.findByAvailableTrue().stream()
            .filter(d -> restaurantId == null || restaurantId.isBlank() || d.getRestaurant().getId().equalsIgnoreCase(restaurantId))
            .filter(d -> vegetarian == null || d.isVegetarian() == vegetarian)
            .filter(d -> jainFriendly == null || d.isJainFriendly() == jainFriendly)
            .filter(d -> maxPrice == null || d.getPrice().compareTo(maxPrice) <= 0)
            .filter(d -> q == null || q.isBlank() || d.getName().toLowerCase().contains(q.toLowerCase()) ||
                (d.getDescription() != null && d.getDescription().toLowerCase().contains(q.toLowerCase())))
            .toList();
    }
}
