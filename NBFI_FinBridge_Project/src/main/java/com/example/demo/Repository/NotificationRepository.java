
package com.example.demo.Repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.demo.Entity.Notification;

@Repository
public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    // All notifications belonging to a particular user
    List<Notification> findByUser_IdOrderByCreatedAtDesc(
            Long userId);

    // Only unread notifications belonging to a user
    List<Notification> findByUser_IdAndIsReadFalseOrderByCreatedAtDesc(
            Long userId);

    // Find a notification only if it belongs to the user
    Optional<Notification> findByIdAndUser_Id(
            Long notificationId,
            Long userId);

    // Count unread notifications
    long countByUser_IdAndIsReadFalse(Long userId);
}