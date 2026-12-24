package com.gigindia.app.communication.repository;

import com.gigindia.app.communication.domain.ChatMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    List<ChatMessage> findByOrderIdOrderByCreatedAtAsc(Long orderId);
    Page<ChatMessage> findByOrderIdOrderByCreatedAtDesc(Long orderId, Pageable pageable);
}
