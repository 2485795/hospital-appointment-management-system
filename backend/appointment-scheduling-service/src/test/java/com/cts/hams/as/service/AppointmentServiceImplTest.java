package com.cts.hams.as.service;

import com.cts.hams.as.client.NotificationClient;
import com.cts.hams.as.client.SlotClient;
import com.cts.hams.as.dto.AppointmentRequestDTO;
import com.cts.hams.as.entity.Appointment;
import com.cts.hams.as.enums.AppointmentStatus;
import com.cts.hams.as.exception.AppointmentNotFoundException;
import com.cts.hams.as.exception.SlotUnavailableException;
import com.cts.hams.as.repository.AppointmentRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceImplTest {

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private SlotClient slotClient;
    @Mock private NotificationClient notificationClient;

    @InjectMocks private AppointmentServiceImpl appointmentService;

    private AppointmentRequestDTO request;
    private Appointment savedAppointment;

    @BeforeEach
    void setUp() {
        // Authenticate as patient userId=10 (must match request.patientId)
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "10", null, List.of(new SimpleGrantedAuthority("ROLE_PATIENT"))));

        request = AppointmentRequestDTO.builder()
                .patientId(10).patientName("Alice")
                .doctorId(20).doctorName("Dr. Smith")
                .department("Cardiology")
                .appointmentDate(LocalDate.now().plusDays(1))
                .slotId(1).slotTime("10:00")
                .build();

        savedAppointment = Appointment.builder()
                .appointmentId(100).patientId(10).patientName("Alice")
                .doctorId(20).doctorName("Dr. Smith").department("Cardiology")
                .slotId(1).slotTime("10:00")
                .appointmentDate(LocalDate.now().plusDays(1))
                .status(AppointmentStatus.SCHEDULED).build();
    }

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void bookAppointment_success() {
        when(appointmentRepository.existsBySlotIdAndStatus(1, AppointmentStatus.SCHEDULED))
                .thenReturn(false);
        when(appointmentRepository.save(any(Appointment.class))).thenReturn(savedAppointment);

        var resp = appointmentService.bookAppointment(request);

        verify(slotClient).holdSlot(1L);
        verify(slotClient).bookSlot(1L);
        verify(appointmentRepository).save(any(Appointment.class));
        org.assertj.core.api.Assertions.assertThat(resp.getAppointmentId()).isEqualTo(100);
    }

    @Test
    void bookAppointment_duplicateSlot_throws() {
        when(appointmentRepository.existsBySlotIdAndStatus(1, AppointmentStatus.SCHEDULED))
                .thenReturn(true);

        assertThatThrownBy(() -> appointmentService.bookAppointment(request))
                .isInstanceOf(SlotUnavailableException.class);

        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void cancelAppointment_success() {
        when(appointmentRepository.findById(100)).thenReturn(Optional.of(savedAppointment));
        when(appointmentRepository.save(any(Appointment.class))).thenReturn(savedAppointment);

        appointmentService.cancelAppointment(100);

        verify(slotClient).cancelSlot(1L);
    }

    @Test
    void cancelAppointment_notFound_throws() {
        when(appointmentRepository.findById(999)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> appointmentService.cancelAppointment(999))
                .isInstanceOf(AppointmentNotFoundException.class);
    }
}
