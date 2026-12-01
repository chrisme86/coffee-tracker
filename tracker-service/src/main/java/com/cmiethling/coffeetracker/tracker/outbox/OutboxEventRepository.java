package com.cmiethling.coffeetracker.tracker.outbox;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    // FOR UPDATE: rows stay locked until commit, so two tracker instances never send the same event at the same time
    // SKIP LOCKED: an instance takes the next free rows instead of waiting for locked ones
    @Query(value = "SELECT * FROM outbox_event WHERE published_at IS NULL ORDER BY id LIMIT :limit FOR UPDATE SKIP LOCKED", nativeQuery = true)
    List<OutboxEvent> lockPending(int limit);

    // backlog for the outbox.pending gauge, served by the partial index on unsent rows
    long countByPublishedAtIsNull();
}
