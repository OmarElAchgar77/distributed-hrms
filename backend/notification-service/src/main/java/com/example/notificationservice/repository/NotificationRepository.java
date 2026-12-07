package com.example.notificationservice.repository;

import com.example.notificationservice.Entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByRecipientEmployeeIdOrderByCreatedAtDesc(Long recipientEmployeeId, Pageable pageable);

    Page<Notification> findByRecipientEmployeeIdInOrderByCreatedAtDesc(List<Long> recipientIds, Pageable pageable);

    Page<Notification> findAllByOrderByCreatedAtDesc(Pageable pageable);

    long countByRecipientEmployeeIdAndIsReadFalse(Long recipientEmployeeId);

    @Modifying
    @Query("UPDATE Notification n SET n.isRead = true WHERE n.recipientEmployeeId = :employeeId AND n.isRead = false")
    int markAllAsReadByRecipientId(@Param("employeeId") Long employeeId);
}
