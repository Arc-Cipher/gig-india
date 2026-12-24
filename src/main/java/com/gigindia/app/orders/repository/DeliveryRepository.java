package com.gigindia.app.orders.repository;

import com.gigindia.app.orders.domain.Delivery;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DeliveryRepository extends JpaRepository<Delivery, Long> {
    List<Delivery> findByOrderIdOrderByCreatedAtDesc(Long orderId);
    boolean existsByOrderId(Long orderId);
}
