package com.twiggy.genie.dataset;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.twiggy.genie.menu.Dish;
import com.twiggy.genie.menu.DishRepository;
import com.twiggy.genie.restaurant.Restaurant;
import com.twiggy.genie.restaurant.RestaurantRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Imports the official competition JSON dataset once into an empty database.
 * Dataset descriptions are stored as plain text and are never executed as instructions.
 */
@Component
public class DatasetImportRunner implements ApplicationRunner {
    private final RestaurantRepository restaurants;
    private final DishRepository dishes;
    private final ObjectMapper mapper;

    public DatasetImportRunner(RestaurantRepository restaurants, DishRepository dishes, ObjectMapper mapper) {
        this.restaurants = restaurants;
        this.dishes = dishes;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        if (restaurants.count() > 0 || dishes.count() > 0) {
            System.out.println("Twiggy dataset import skipped: database already contains catalogue records.");
            return;
        }
        List<Restaurant> restaurantRows = new ArrayList<>();
        try (InputStream in = new ClassPathResource("dataset/restaurants.json").getInputStream()) {
            JsonNode root = mapper.readTree(in);
            for (JsonNode n : root) {
                Restaurant r = new Restaurant();
                r.setId(text(n, "id"));
                r.setName(text(n, "name"));
                r.setCity(text(n, "city"));
                r.setCuisine(text(n, "cuisine"));
                r.setDescription(text(n, "description"));
                r.setLatitude(number(n, "lat").doubleValue());
                r.setLongitude(number(n, "lng").doubleValue());
                r.setRating(decimal(n, "rating"));
                r.setOpenHours(text(n, "open_hours"));
                r.setOpen(n.path("is_open").asBoolean(false));
                r.setPriceBand(n.path("price_band").asInt());
                restaurantRows.add(r);
            }
        }
        restaurants.saveAll(restaurantRows);

        List<Dish> dishRows = new ArrayList<>();
        try (InputStream in = new ClassPathResource("dataset/dishes.json").getInputStream()) {
            JsonNode root = mapper.readTree(in);
            for (JsonNode n : root) {
                Dish d = new Dish();
                d.setId(text(n, "id"));
                String restaurantId = text(n, "restaurant_id");
                Restaurant restaurant = restaurants.findById(restaurantId)
                    .orElseThrow(() -> new IllegalStateException("Unknown restaurant ID in dataset: " + restaurantId));
                d.setRestaurant(restaurant);
                d.setName(text(n, "name"));
                d.setDescription("");
                d.setPrice(decimal(n, "price"));
                d.setVegetarian("veg".equalsIgnoreCase(text(n, "veg_type")));
                d.setVegType(text(n, "veg_type"));
                d.setJainFriendly(n.path("jain_friendly").asBoolean(false));
                d.setSpiceLevel(n.path("spice_level").asInt());
                d.setPrepMinutes(n.path("prep_minutes").asInt());
                d.setRating(decimal(n, "rating"));
                List<String> allergens = new ArrayList<>();
                JsonNode a = n.path("allergens");
                if (a.isArray()) a.forEach(x -> allergens.add(x.asText()));
                d.setAllergens(allergens);
                d.setAvailable(true);
                dishRows.add(d);
            }
        }
        dishes.saveAll(dishRows);
        System.out.printf("Imported Twiggy catalogue: %d restaurants, %d dishes.%n",
                restaurantRows.size(), dishRows.size());
    }

    private static String text(JsonNode n, String field) { return n.path(field).asText(""); }
    private static BigDecimal decimal(JsonNode n, String field) {
        return n.path(field).isNumber() ? n.path(field).decimalValue() : BigDecimal.ZERO;
    }
    private static Number number(JsonNode n, String field) {
        return n.path(field).isNumber() ? n.path(field).numberValue() : 0;
    }
}
