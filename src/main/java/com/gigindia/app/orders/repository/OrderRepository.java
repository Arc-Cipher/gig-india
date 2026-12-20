package com.gigindia.app.orders.repository;

import com.gigindia.app.orders.domain.GigOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<GigOrder, Long> {
    List<GigOrder> findByClientId(Long clientId);
    List<GigOrder> findByFreelancerId(Long freelancerId);
}
