package com.twiggy.genie.menu;

import com.twiggy.genie.restaurant.Restaurant;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity @Table(name="dishes")
public class Dish {
 @Id @Column(length=8) private String id;
 @ManyToOne(optional=false) @JoinColumn(name="restaurant_id") private Restaurant restaurant;
 @Column(nullable=false) private String name;
 @Column(length=2000) private String description;
 @Column(nullable=false,precision=10,scale=2) private BigDecimal price;
 private boolean vegetarian; private String vegType; private boolean jainFriendly; private Integer spiceLevel; private Integer prepMinutes; private BigDecimal rating;
 @ElementCollection(fetch=FetchType.EAGER) @CollectionTable(name="dish_allergens",joinColumns=@JoinColumn(name="dish_id"))
 @Column(name="allergen") private List<String> allergens=new ArrayList<>();
 private boolean available=true;
 public String getId(){return id;} public Restaurant getRestaurant(){return restaurant;} public String getName(){return name;}
 public String getDescription(){return description;} public BigDecimal getPrice(){return price;}
 public boolean isVegetarian(){return vegetarian;} public String getVegType(){return vegType;} public boolean isJainFriendly(){return jainFriendly;}
 public Integer getSpiceLevel(){return spiceLevel;} public Integer getPrepMinutes(){return prepMinutes;} public BigDecimal getRating(){return rating;}
 public List<String> getAllergens(){return allergens;} public boolean isAvailable(){return available;}
 public void setId(String v){id=v;} public void setRestaurant(Restaurant v){restaurant=v;} public void setName(String v){name=v;}
 public void setDescription(String v){description=v;} public void setPrice(BigDecimal v){price=v;}
 public void setVegetarian(boolean v){vegetarian=v;} public void setVegType(String v){vegType=v;} public void setJainFriendly(boolean v){jainFriendly=v;}
 public void setSpiceLevel(Integer v){spiceLevel=v;} public void setPrepMinutes(Integer v){prepMinutes=v;} public void setRating(BigDecimal v){rating=v;}
 public void setAllergens(List<String> v){allergens=v==null?new ArrayList<>():new ArrayList<>(v);}
 public void setAvailable(boolean v){available=v;}
}
