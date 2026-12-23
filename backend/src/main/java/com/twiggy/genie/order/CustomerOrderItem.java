package com.twiggy.genie.order;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "customer_order_items")
public class CustomerOrderItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_id", nullable = false) private CustomerOrder order;
    @Column(nullable = false, length = 8) private String dishId;
    @Column(nullable = false) private String dishName;
    @Column(nullable = false) private Integer quantity;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal unitPrice;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal lineTotal;
    public Long getId() { return id; }
    public String getDishId() { return dishId; }
    public String getDishName() { return dishName; }
    public Integer getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getLineTotal() { return lineTotal; }
    public void setOrder(CustomerOrder v) { order = v; }
    public void setDishId(String v) { dishId = v; }
    public void setDishName(String v) { dishName = v; }
    public void setQuantity(Integer v) { quantity = v; }
    public void setUnitPrice(BigDecimal v) { unitPrice = v; }
    public void setLineTotal(BigDecimal v) { lineTotal = v; }
}
