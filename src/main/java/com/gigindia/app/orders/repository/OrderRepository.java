package com.gigindia.app.orders.repository;

import com.gigindia.app.orders.domain.GigOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrderRepository extends JpaRepository<GigOrder, Long> {
    List<GigOrder> findByClientId(Long clientId);
    List<GigOrder> findByFreelancerId(Long freelancerId);
    Page<GigOrder> findByClientIdOrderByCreatedAtDesc(Long clientId, Pageable pageable);
    Page<GigOrder> findByFreelancerIdOrderByCreatedAtDesc(Long freelancerId, Pageable pageable);

    @Query("select (count(o) > 0) from GigOrder o where o.id = :orderId and (o.client.email = :email or o.freelancer.email = :email)")
    boolean isParticipant(@Param("orderId") Long orderId, @Param("email") String email);

    boolean existsByGigPackageId(Long gigPackageId);
}
