package com.twiggy.genie.restaurant;

import com.twiggy.genie.menu.DishRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/restaurants")
public class RestaurantController {
    private final RestaurantRepository restaurants;
    private final DishRepository dishes;

    public RestaurantController(RestaurantRepository restaurants, DishRepository dishes) {
        this.restaurants = restaurants;
        this.dishes = dishes;
    }

    @GetMapping
    public List<Restaurant> search(
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String cuisine,
            @RequestParam(required = false) Boolean open,
            @RequestParam(required = false) BigDecimal minRating) {
        List<Restaurant> result = city == null || city.isBlank()
                ? restaurants.findAll() : restaurants.findByCityIgnoreCase(city);
        return result.stream()
                .filter(r -> cuisine == null || cuisine.isBlank()
                        || (r.getCuisine() != null && r.getCuisine().equalsIgnoreCase(cuisine)))
                .filter(r -> open == null || r.isOpen() == open)
                .filter(r -> minRating == null || (r.getRating() != null && r.getRating().compareTo(minRating) >= 0))
                .toList();
    }

    @GetMapping("/{id}/menu")
    public List<?> menu(@PathVariable String id) {
        if (!restaurants.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found");
        }
        return dishes.findByRestaurantIdAndAvailableTrue(id);
    }
}
