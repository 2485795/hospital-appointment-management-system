package com.cts.hams.notificationservice.service;

import com.cts.hams.notificationservice.client.ProfileClient;
import com.cts.hams.notificationservice.dto.*;
import com.cts.hams.notificationservice.entity.Notification;
import com.cts.hams.notificationservice.exception.NotificationNotFoundException;
import com.cts.hams.notificationservice.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock private NotificationRepository notificationRepository;
    @Mock private EmailService            emailService;
    @Mock private ProfileClient           profileClient;

    @InjectMocks private NotificationServiceImpl notificationService;

    private NotificationRequestDTO request;
    private Notification notification;
    private PatientDTO patient;
    private DoctorDTO doctor;

    @BeforeEach
    void setUp() {
        request = NotificationRequestDTO.builder()
                .patientId(1L).doctorId(1L).type("APPOINTMENT_BOOKED")
                .recipientType("BOTH").appointmentDate("Apr 10, 2026")
                .appointmentTime("10:00 AM").roomNo("Room 4").build();

        notification = Notification.builder()
                .notificationId(1L).patientId(1L).doctorId(1L)
                .recipientType("BOTH").message("msg").type("APPOINTMENT_BOOKED")
                .status("UNREAD").timestamp(LocalDateTime.now()).build();

        patient = PatientDTO.builder().patientId(1L).name("Harish").email("h@x.com").build();
        doctor  = DoctorDTO.builder().doctorId(1L).name("Kumar").email("k@x.com").build();
    }

    @Test
    void createNotification_savesAndReturns() {
        when(profileClient.getPatientById(1L)).thenReturn(patient);
        when(profileClient.getDoctorById(1L)).thenReturn(doctor);
        when(notificationRepository.save(any(Notification.class))).thenReturn(notification);

        NotificationResponseDTO response = notificationService.createNotification(request);

        assertNotNull(response);
        assertEquals(1L, response.getNotificationId());
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void markAsRead_success() {
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(notification));
        when(notificationRepository.save(any(Notification.class))).thenReturn(notification);

        notificationService.markAsRead(1L);

        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void markAsRead_notFound_throws() {
        when(notificationRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NotificationNotFoundException.class,
                () -> notificationService.markAsRead(99L));
    }

    @Test
    void delete_success() {
        when(notificationRepository.existsById(1L)).thenReturn(true);
        notificationService.deleteNotification(1L);
        verify(notificationRepository).deleteById(1L);
    }

    @Test
    void delete_notFound_throws() {
        when(notificationRepository.existsById(99L)).thenReturn(false);
        assertThrows(NotificationNotFoundException.class,
                () -> notificationService.deleteNotification(99L));
    }

    @Test
    void markAllAsRead_callsBatchUpdate() {
        when(notificationRepository.markAllReadForPatient(1L)).thenReturn(3);
        int n = notificationService.markAllAsRead(1L);
        assertEquals(3, n);
        verify(notificationRepository).markAllReadForPatient(1L);
    }

    @Test
    void getUnreadCount_returnsCount() {
        when(notificationRepository.countByPatientIdAndStatus(1L, "UNREAD")).thenReturn(5L);
        assertEquals(5L, notificationService.getUnreadCount(1L));
    }

    @Test
    void getUnreadNotifications_returnsList() {
        when(notificationRepository.findByPatientIdAndStatus(1L, "UNREAD"))
                .thenReturn(List.of(notification));
        assertEquals(1, notificationService.getUnreadNotifications(1L).size());
    }
}
