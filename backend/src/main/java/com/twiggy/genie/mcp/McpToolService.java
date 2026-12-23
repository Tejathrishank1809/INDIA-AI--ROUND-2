package com.twiggy.genie.mcp;

import com.twiggy.genie.cart.CartService;
import com.twiggy.genie.order.OrderService;
import com.twiggy.genie.menu.DishRepository;
import com.twiggy.genie.restaurant.Restaurant;
import com.twiggy.genie.restaurant.RestaurantRepository;
import com.twiggy.genie.security.JwtAuthenticationFilter.AuthUser;

import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class McpToolService {

    private final RestaurantRepository restaurants;
    private final DishRepository dishes;
    private final CartService carts;
    private final OrderService orders;

    public McpToolService(
            RestaurantRepository restaurants,
            DishRepository dishes,
            CartService carts,
            OrderService orders) {

        this.restaurants = restaurants;
        this.dishes = dishes;
        this.carts = carts;
        this.orders = orders;
    }

    public Object callTool(
            String name,
            Map<String, Object> args,
            AuthUser user) {

        if (user == null || user.id() == null) {
            throw new IllegalArgumentException("Authentication required");
        }

        Long uid = user.id();

        return switch (name) {
            case "search_restaurants" ->
                    searchRestaurants(args);

            case "get_menu" ->
                    getMenu(required(args, "restaurant_id"));

            case "add_to_cart" ->
                    carts.add(
                            uid,
                            required(args, "dish_id"),
                            integer(args, "quantity", 1)
                    );

            case "view_cart" ->
                    carts.view(uid);

            case "preview_order" ->
                    orders.preview(uid);

            case "place_order" ->
                    orders.place(
                            uid,
                            required(args, "confirmation_id"),
                            Boolean.TRUE.equals(args.get("confirm"))
                    );

            case "track_order" ->
                    orders.track(uid, longValue(args, "order_id"));

            case "cancel_order" ->
                    orders.cancel(uid, longValue(args, "order_id"));

            default ->
                    throw new IllegalArgumentException(
                            "Unknown tool: " + name
                    );
        };
    }

    private List<Map<String, Object>> searchRestaurants(
            Map<String, Object> args) {

        String city = optional(args, "city");
        String cuisine = optional(args, "cuisine");

        List<Restaurant> found =
                city == null
                        ? restaurants.findAll()
                        : restaurants.findByCityIgnoreCase(city);

        return found.stream()
                .filter(Restaurant::isOpen)
                .filter(r ->
                        cuisine == null ||
                        (r.getCuisine() != null &&
                         r.getCuisine().equalsIgnoreCase(cuisine))
                )
                .map(r -> {
                    Map<String, Object> result =
                            new LinkedHashMap<>();

                    result.put("id", r.getId());
                    result.put("name", r.getName());
                    result.put("city", r.getCity());
                    result.put("cuisine", r.getCuisine());
                    result.put("rating", r.getRating());
                    result.put("openHours", r.getOpenHours());
                    result.put("priceBand", r.getPriceBand());

                    return result;
                })
                .toList();
    }

    private Object getMenu(String restaurantId) {

        if (!restaurants.existsById(restaurantId)) {
            throw new IllegalArgumentException(
                    "Restaurant not found"
            );
        }

        return dishes
                .findByRestaurantIdAndAvailableTrue(restaurantId)
                .stream()
                .map(d -> {
                    Map<String, Object> result =
                            new LinkedHashMap<>();

                    result.put("id", d.getId());
                    result.put("name", d.getName());
                    result.put("description", d.getDescription());
                    result.put("price", d.getPrice());
                    result.put("vegetarian", d.isVegetarian());
                    result.put("jainFriendly", d.isJainFriendly());
                    result.put("allergens", d.getAllergens());
                    result.put("available", d.isAvailable());

                    return result;
                })
                .toList();
    }

    public List<Map<String, Object>> toolDefinitions() {

        List<Map<String, Object>> list =
                new ArrayList<>();

        list.add(tool(
                "search_restaurants",
                "Find open restaurants, optionally by city and cuisine.",
                schema(
                        Map.of(
                                "city", prop("string"),
                                "cuisine", prop("string")
                        ),
                        List.of()
                )
        ));

        list.add(tool(
                "get_menu",
                "Get available dishes for a restaurant.",
                schema(
                        Map.of(
                                "restaurant_id", prop("string")
                        ),
                        List.of("restaurant_id")
                )
        ));

        list.add(tool(
                "add_to_cart",
                "Add a dish to the authenticated user's cart. Backend diet and allergen checks are enforced.",
                schema(
                        Map.of(
                                "dish_id", prop("string"),
                                "quantity", prop("integer")
                        ),
                        List.of("dish_id", "quantity")
                )
        ));

        list.add(tool(
                "view_cart",
                "View the authenticated user's cart and subtotal.",
                schema(Map.of(), List.of())
        ));

        list.add(tool(
                "preview_order",
                "Create an order preview. Does not place the order.",
                schema(Map.of(), List.of())
        ));

        list.add(tool(
                "place_order",
                "Place a previously previewed order only after explicit user confirmation.",
                schema(
                        Map.of(
                                "confirmation_id", prop("string"),
                                "confirm", prop("boolean")
                        ),
                        List.of("confirmation_id", "confirm")
                )
        ));

        list.add(tool(
                "track_order",
                "Track an order belonging to the authenticated user.",
                schema(
                        Map.of(
                                "order_id", prop("integer")
                        ),
                        List.of("order_id")
                )
        ));

        list.add(tool(
                "cancel_order",
                "Cancel an order belonging to the authenticated user when its status permits.",
                schema(
                        Map.of(
                                "order_id", prop("integer")
                        ),
                        List.of("order_id")
                )
        ));

        return list;
    }

    private Map<String, Object> tool(
            String name,
            String description,
            Map<String, Object> inputSchema) {

        return Map.of(
                "name", name,
                "description", description,
                "inputSchema", inputSchema
        );
    }

    private Map<String, Object> schema(
            Map<String, Object> properties,
            List<String> required) {

        Map<String, Object> schema =
                new LinkedHashMap<>();

        schema.put("type", "object");
        schema.put("properties", properties);
        schema.put("required", required);
        schema.put("additionalProperties", false);

        return schema;
    }

    private Map<String, Object> prop(String type) {
        return Map.of("type", type);
    }

    private String required(
            Map<String, Object> args,
            String key) {

        String value = optional(args, key);

        if (value == null) {
            throw new IllegalArgumentException(
                    "Missing required argument: " + key
            );
        }

        return value;
    }

    private String optional(
            Map<String, Object> args,
            String key) {

        Object value = args.get(key);

        return value == null ||
                String.valueOf(value).isBlank()
                ? null
                : String.valueOf(value);
    }

    private int integer(
            Map<String, Object> args,
            String key,
            int fallback) {

        Object value = args.get(key);

        return value == null
                ? fallback
                : Integer.parseInt(String.valueOf(value));
    }

    private Long longValue(
            Map<String, Object> args,
            String key) {

        return Long.valueOf(required(args, key));
    }
}