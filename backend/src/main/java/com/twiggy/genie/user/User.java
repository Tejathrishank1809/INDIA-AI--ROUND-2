package com.twiggy.genie.user;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name="app_users")
public class User {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, unique=true) private String email;
    @Column(nullable=false) private String passwordHash;
    @Column(nullable=false) private String fullName;
    private String address;
    @Column(nullable=false) private String diet = "veg";
    @ElementCollection(fetch=FetchType.EAGER)
    @CollectionTable(name="user_allergens", joinColumns=@JoinColumn(name="user_id"))
    @Column(name="allergen") private List<String> allergens = new ArrayList<>();
    @Column(nullable=false, precision=10, scale=2) private BigDecimal defaultBudget = new BigDecimal("500.00");
    @Column(nullable=false) private String city;
    public Long getId(){return id;} public String getEmail(){return email;}
    public String getPasswordHash(){return passwordHash;} public String getFullName(){return fullName;}
    public String getAddress(){return address;} public String getDiet(){return diet;}
    public List<String> getAllergens(){return allergens;} public BigDecimal getDefaultBudget(){return defaultBudget;}
    public String getCity(){return city;}
    public void setEmail(String v){email=v;} public void setPasswordHash(String v){passwordHash=v;}
    public void setFullName(String v){fullName=v;} public void setAddress(String v){address=v;}
    public void setDiet(String v){diet=v;} public void setAllergens(List<String> v){allergens=v==null?new ArrayList<>():new ArrayList<>(v);}
    public void setDefaultBudget(BigDecimal v){defaultBudget=v;} public void setCity(String v){city=v;}
}
