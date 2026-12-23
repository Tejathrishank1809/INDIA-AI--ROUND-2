package com.twiggy.genie.restaurant;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity @Table(name="restaurants")
public class Restaurant {
 @Id @Column(length=8) private String id;
 @Column(nullable=false) private String name;
 private String city; private String cuisine; private String description; private String openHours; private Integer priceBand;
 private BigDecimal rating; private Integer averagePrepMinutes;
 private Double latitude; private Double longitude;
 @Column(nullable=false) private boolean open=true;
 public String getId(){return id;} public String getName(){return name;} public String getCity(){return city;}
 public String getCuisine(){return cuisine;} public String getDescription(){return description;} public String getOpenHours(){return openHours;} public Integer getPriceBand(){return priceBand;}
 public BigDecimal getRating(){return rating;} public Integer getAveragePrepMinutes(){return averagePrepMinutes;}
 public Double getLatitude(){return latitude;} public Double getLongitude(){return longitude;} public boolean isOpen(){return open;}
 public void setId(String v){id=v;} public void setName(String v){name=v;} public void setCity(String v){city=v;} public void setCuisine(String v){cuisine=v;}
 public void setDescription(String v){description=v;} public void setOpenHours(String v){openHours=v;} public void setPriceBand(Integer v){priceBand=v;} public void setRating(BigDecimal v){rating=v;}
 public void setAveragePrepMinutes(Integer v){averagePrepMinutes=v;} public void setLatitude(Double v){latitude=v;}
 public void setLongitude(Double v){longitude=v;} public void setOpen(boolean v){open=v;}
}
