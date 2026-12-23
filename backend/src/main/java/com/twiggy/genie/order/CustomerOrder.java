package com.twiggy.genie.order;

import com.twiggy.genie.user.User;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "customer_orders")
public class CustomerOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, unique = true, length = 36) private String confirmationId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id", nullable = false) private User user;
    @Column(nullable = false) private String restaurantId;
    @Column(nullable = false) private String restaurantName;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal total;
    @Column(nullable = false, length = 32) private String status;
    @Column(nullable = false) private Instant createdAt;
    private Instant updatedAt;
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true) private List<CustomerOrderItem> items = new ArrayList<>();

    public Long getId() { return id; }
    public String getConfirmationId() { return confirmationId; }
    public User getUser() { return user; }
    public String getRestaurantId() { return restaurantId; }
    public String getRestaurantName() { return restaurantName; }
    public BigDecimal getTotal() { return total; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public List<CustomerOrderItem> getItems() { return items; }
    public void setConfirmationId(String v) { confirmationId = v; }
    public void setUser(User v) { user = v; }
    public void setRestaurantId(String v) { restaurantId = v; }
    public void setRestaurantName(String v) { restaurantName = v; }
    public void setTotal(BigDecimal v) { total = v; }
    public void setStatus(String v) { status = v; }
    public void setCreatedAt(Instant v) { createdAt = v; }
    public void setUpdatedAt(Instant v) { updatedAt = v; }
}
