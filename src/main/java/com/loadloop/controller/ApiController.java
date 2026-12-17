package com.loadloop.controller;

import com.loadloop.security.CustomUserDetails;
import com.loadloop.service.LoadMatchingService;
import com.loadloop.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Lightweight JSON endpoints for interactive UI updates (notifications & distance preview).
 */
@RestController
@RequestMapping("/api")
public class ApiController {

    private final NotificationService notificationService;
    private final LoadMatchingService loadMatchingService;

    public ApiController(NotificationService notificationService, LoadMatchingService loadMatchingService) {
        this.notificationService = notificationService;
        this.loadMatchingService = loadMatchingService;
    }

    @PostMapping("/notifications/{id}/read")
    public ResponseEntity<Map<String, Object>> markNotificationRead(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal) {
        notificationService.markAsRead(id, principal.getId());
        long unread = notificationService.getUnreadCount(principal.getId());
        return ResponseEntity.ok(Map.of("ok", true, "unreadCount", unread));
    }

    @PostMapping("/notifications/read-all")
    public ResponseEntity<Map<String, Object>> markAllNotificationsRead(
            @AuthenticationPrincipal CustomUserDetails principal) {
        notificationService.markAllAsRead(principal.getId());
        return ResponseEntity.ok(Map.of("ok", true, "unreadCount", 0));
    }

    @GetMapping("/loads/estimate-distance")
    public ResponseEntity<Map<String, Object>> estimateDistance(
            @RequestParam String pickup,
            @RequestParam String destination) {
        int km = loadMatchingService.estimateDistanceKm(pickup, destination);
        double fuelLiters = Math.round(km * 0.28 * 10.0) / 10.0;
        double co2Kg = Math.round(fuelLiters * 2.68 * 10.0) / 10.0;
        return ResponseEntity.ok(Map.of(
                "distanceKm", km,
                "fuelSavedLiters", fuelLiters,
                "co2SavedKg", co2Kg
        ));
    }
}
