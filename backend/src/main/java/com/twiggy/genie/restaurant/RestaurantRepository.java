package com.twiggy.genie.restaurant;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface RestaurantRepository extends JpaRepository<Restaurant,String> {
 List<Restaurant> findByCityIgnoreCaseAndOpenTrue(String city);
 List<Restaurant> findByCityIgnoreCase(String city);
}
