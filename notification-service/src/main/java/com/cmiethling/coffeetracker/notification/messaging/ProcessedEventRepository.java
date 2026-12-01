package com.cmiethling.coffeetracker.notification.messaging;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, UUID> {

    // 1 = first delivery, 0 = id already known; one statement, so two parallel deliveries can't both get 1
    @Modifying
    @Query(value = "INSERT INTO processed_event (event_id) VALUES (:eventId) ON CONFLICT DO NOTHING", nativeQuery = true)
    int markProcessed(UUID eventId);
}
