package com.cts.hams.notificationservice.service;

import com.cts.hams.notificationservice.dto.NotificationRequestDTO;
import com.cts.hams.notificationservice.dto.NotificationResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NotificationService {

    NotificationResponseDTO createNotification(NotificationRequestDTO requestDTO);

    Page<NotificationResponseDTO> getNotificationsByPatient(Long patientId, Pageable pageable);
    java.util.List<NotificationResponseDTO> getUnreadNotifications(Long patientId);
    Long getUnreadCount(Long patientId);
    int  markAllAsRead(Long patientId);

    Page<NotificationResponseDTO> getNotificationsByDoctor(Long doctorId, Pageable pageable);
    java.util.List<NotificationResponseDTO> getUnreadNotificationsForDoctor(Long doctorId);
    Long getUnreadCountForDoctor(Long doctorId);
    int  markAllAsReadForDoctor(Long doctorId);

    NotificationResponseDTO markAsRead(Long notificationId);
    void deleteNotification(Long notificationId);
    Page<NotificationResponseDTO> getAllNotifications(Pageable pageable);

    /** Find notifications whose patientId OR doctorId is in the given list. */
    java.util.List<NotificationResponseDTO> findByAnyId(java.util.List<Long> ids);

    /** Total count of all UNREAD notifications across all users (for diagnostics). */
    long countAllUnread();
}
