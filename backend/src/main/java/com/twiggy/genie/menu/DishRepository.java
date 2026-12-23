package com.twiggy.genie.menu;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface DishRepository extends JpaRepository<Dish,String> {
 List<Dish> findByRestaurantIdAndAvailableTrue(String restaurantId);
 List<Dish> findByAvailableTrue();
}
