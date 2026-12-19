
package com.example.demo.Controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.DTO.NotificationResponse;
import com.example.demo.Entity.Notification;
import com.example.demo.Entity.User;
import com.example.demo.Repository.UserRepository;
import com.example.demo.Service.NotificationService;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    private final UserRepository userRepository;

    public NotificationController(
            NotificationService notificationService,
            UserRepository userRepository) {

        this.notificationService = notificationService;
        this.userRepository = userRepository;
    }

    // Get all notifications of logged-in user
    @GetMapping
    public ResponseEntity<List<NotificationResponse>>
            getMyNotifications(Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        List<NotificationResponse> notifications =
                notificationService
                        .getUserNotifications(user.getId())
                        .stream()
                        .map(NotificationResponse::new)
                        .toList();

        return ResponseEntity.ok(notifications);
    }

    // Get unread notifications
    @GetMapping("/unread")
    public ResponseEntity<List<NotificationResponse>>
            getUnreadNotifications(Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        List<NotificationResponse> notifications =
                notificationService
                        .getUnreadNotifications(user.getId())
                        .stream()
                        .map(NotificationResponse::new)
                        .toList();

        return ResponseEntity.ok(notifications);
    }

    // Get unread notification count
    @GetMapping("/unread/count")
    public ResponseEntity<Long> getUnreadCount(
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        long count = notificationService
                .getUnreadCount(user.getId());

        return ResponseEntity.ok(count);
    }

    // Mark notification as read
    @PutMapping("/{notificationId}/read")
    public ResponseEntity<NotificationResponse> markAsRead(
            @PathVariable Long notificationId,
            Authentication authentication) {

        User user = getAuthenticatedUser(authentication);

        Notification notification =
                notificationService.markAsRead(
                        notificationId,
                        user.getId());

        return ResponseEntity.ok(
                new NotificationResponse(notification));
    }

    // Identify logged-in user
    private User getAuthenticatedUser(
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new RuntimeException(
                    "User is not authenticated.");
        }

        User user = userRepository.findByEmail(
                authentication.getName());

        if (user == null) {
            throw new RuntimeException(
                    "Authenticated user not found.");
        }

        return user;
    }
}