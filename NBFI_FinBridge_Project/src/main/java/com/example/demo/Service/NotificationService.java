
package com.example.demo.Service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.Entity.Notification;
import com.example.demo.Entity.User;
import com.example.demo.Repository.NotificationRepository;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(
            NotificationRepository notificationRepository) {

        this.notificationRepository = notificationRepository;
    }

    // Send and save notification
    @Transactional
    public Notification sendNotification(
            User user,
            String message) {

        if (user == null) {
            throw new RuntimeException(
                    "Notification user is required.");
        }

        if (message == null || message.isBlank()) {
            throw new RuntimeException(
                    "Notification message is required.");
        }

        Notification notification = new Notification();

        notification.setUser(user);
        notification.setMessage(message);
        notification.setRead(false);

        return notificationRepository.save(notification);
    }

    // Save an existing notification
    @Transactional
    public Notification sendNotification(
            Notification notification) {

        if (notification == null
                || notification.getUser() == null
                || notification.getMessage() == null
                || notification.getMessage().isBlank()) {

            throw new RuntimeException(
                    "Valid notification details are required.");
        }

        return notificationRepository.save(notification);
    }

    // Get all user notifications
    @Transactional(readOnly = true)
    public List<Notification> getUserNotifications(
            Long userId) {

        return notificationRepository
                .findByUser_IdOrderByCreatedAtDesc(userId);
    }

    // Get unread notifications
    @Transactional(readOnly = true)
    public List<Notification> getUnreadNotifications(
            Long userId) {

        return notificationRepository
                .findByUser_IdAndIsReadFalseOrderByCreatedAtDesc(
                        userId);
    }

    // Count unread notifications
    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {

        return notificationRepository
                .countByUser_IdAndIsReadFalse(userId);
    }

    // Mark notification as read
    @Transactional
    public Notification markAsRead(
            Long notificationId,
            Long userId) {

        Notification notification = notificationRepository
                .findByIdAndUser_Id(notificationId, userId)
                .orElseThrow(() -> new RuntimeException(
                        "Notification not found for this user."));

        notification.setRead(true);

        return notificationRepository.save(notification);
    }
}