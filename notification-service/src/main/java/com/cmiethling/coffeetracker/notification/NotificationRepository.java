package com.cmiethling.coffeetracker.notification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    // id as tie-breaker for notifications with the same timestamp
    List<Notification> findAllByOrderByCreatedAtDescIdDesc();

    List<Notification> findAllByPersonIdOrderByCreatedAtDescIdDesc(long personId);
}
