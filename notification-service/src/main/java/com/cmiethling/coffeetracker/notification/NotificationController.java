package com.cmiethling.coffeetracker.notification;

import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// read-only endpoint to look at the stored notifications; no OpenAPI spec, the events are this service's contract
@RestController
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    // newest first, optionally only for one person
    @GetMapping("/notifications")
    public List<NotificationDto> list(@RequestParam(required = false) final @Nullable Long personId) {
        return this.notificationService.list(personId);
    }
}
