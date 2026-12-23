package com.twiggy.genie.order;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, Long> {
    Optional<CustomerOrder> findByIdAndUser_Id(Long id, Long userId);
    Optional<CustomerOrder> findByConfirmationIdAndUser_Id(String confirmationId, Long userId);
    List<CustomerOrder> findAllByUser_IdOrderByCreatedAtDesc(Long userId);
}
