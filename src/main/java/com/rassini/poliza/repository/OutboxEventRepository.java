package com.rassini.poliza.repository;

import com.rassini.poliza.entity.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {
    List<OutboxEvent> findByStatusInAndNextAttemptAtBeforeOrderByCreatedAtAsc(List<String> statuses, LocalDateTime now);
    List<OutboxEvent> findByAggregateIdOrderByCreatedAtAsc(String aggregateId);
    Optional<OutboxEvent> findByIdempotencyKey(String idempotencyKey);
}
