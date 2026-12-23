package com.twiggy.genie.cart;

import com.twiggy.genie.menu.Dish;
import com.twiggy.genie.menu.DishRepository;
import com.twiggy.genie.user.User;
import com.twiggy.genie.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional
public class CartService {
    private final CartRepository carts;
    private final DishRepository dishes;
    private final UserRepository users;

    public CartService(CartRepository carts, DishRepository dishes, UserRepository users) {
        this.carts = carts; this.dishes = dishes; this.users = users;
    }

    public record CartLine(Long itemId, String dishId, String dishName, String restaurantId,
                           String restaurantName, Integer quantity, BigDecimal unitPrice, BigDecimal lineTotal) {}
    public record CartResponse(Long cartId, Long userId, String restaurantId,
                               List<CartLine> items, BigDecimal subtotal) {}

    private User user(Long id) {
        return users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private Cart getOrCreate(Long userId) {
        User u = user(userId);
        return carts.findByUser_Id(userId).orElseGet(() -> {
            Cart c = new Cart(); c.setUser(u); return carts.save(c);
        });
    }

    public CartResponse view(Long userId) { return response(getOrCreate(userId)); }

    public CartResponse add(Long userId, String dishId, int quantity) {
        if (quantity < 1 || quantity > 20) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be between 1 and 20");
        Cart cart = getOrCreate(userId);
        Dish dish = dishes.findById(dishId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dish not found"));
        if (!dish.isAvailable()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dish is unavailable");
        if (!dish.getRestaurant().isOpen()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Restaurant is closed");
        if (!cart.getItems().isEmpty() && cart.getItems().stream().anyMatch(i -> !i.getDish().getRestaurant().getId().equals(dish.getRestaurant().getId())))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A cart can contain items from only one restaurant. Clear the cart before switching restaurants.");
        validateDietAndAllergens(user(userId), dish);
        CartItem item = cart.getItems().stream().filter(i -> i.getDish().getId().equals(dishId)).findFirst().orElse(null);
        if (item == null) {
            item = new CartItem(); item.setCart(cart); item.setDish(dish); item.setQuantity(quantity); item.setUnitPrice(dish.getPrice()); cart.getItems().add(item);
        } else {
            int next = item.getQuantity() + quantity;
            if (next > 20) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Maximum quantity per dish is 20");
            item.setQuantity(next);
        }
        return response(carts.saveAndFlush(cart));
    }

    private void validateDietAndAllergens(User user, Dish dish) {
        String diet = user.getDiet() == null ? "" : user.getDiet().toLowerCase();
        if ((diet.equals("veg") || diet.equals("jain")) && !dish.isVegetarian())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dish does not match your vegetarian dietary preference");
        if (diet.equals("jain") && !dish.isJainFriendly())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dish is not marked Jain-friendly");
        if (user.getAllergens() != null && dish.getAllergens() != null) {
            for (String allergen : user.getAllergens()) {
                if (dish.getAllergens().stream().anyMatch(a -> a.equalsIgnoreCase(allergen)))
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dish contains an allergen in your profile: " + allergen);
            }
        }
    }

    public CartResponse update(Long userId, Long itemId, int quantity) {
        if (quantity < 1 || quantity > 20) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be between 1 and 20");
        Cart cart = getOrCreate(userId);
        CartItem item = ownedItem(cart, itemId); item.setQuantity(quantity);
        return response(carts.saveAndFlush(cart));
    }

    public CartResponse remove(Long userId, Long itemId) {
        Cart cart = getOrCreate(userId); cart.getItems().remove(ownedItem(cart, itemId));
        return response(carts.saveAndFlush(cart));
    }

    public CartResponse clear(Long userId) {
        Cart cart = getOrCreate(userId); cart.getItems().clear();
        return response(carts.saveAndFlush(cart));
    }

    private CartItem ownedItem(Cart cart, Long itemId) {
        return cart.getItems().stream().filter(i -> i.getId().equals(itemId)).findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cart item not found"));
    }

    private CartResponse response(Cart cart) {
        List<CartLine> lines = cart.getItems().stream().map(i -> {
            Dish d = i.getDish();
            return new CartLine(i.getId(), d.getId(), d.getName(), d.getRestaurant().getId(), d.getRestaurant().getName(),
                i.getQuantity(), i.getUnitPrice(), i.getUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())));
        }).toList();
        BigDecimal total = lines.stream().map(CartLine::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        String restaurantId = cart.getItems().isEmpty() ? null : cart.getItems().get(0).getDish().getRestaurant().getId();
        return new CartResponse(cart.getId(), cart.getUser().getId(), restaurantId, lines, total);
    }
}
