package com.cts.hams.as.service;

import com.cts.hams.as.dto.AppointmentRequestDTO;
import com.cts.hams.as.dto.AppointmentResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AppointmentService {

    AppointmentResponseDTO bookAppointment(AppointmentRequestDTO requestDTO);

    AppointmentResponseDTO rescheduleAppointment(Integer appointmentId, Integer newSlotId);

    AppointmentResponseDTO cancelAppointment(Integer appointmentId);

    AppointmentResponseDTO getAppointmentById(Integer appointmentId);

    Page<AppointmentResponseDTO> getAppointmentsByPatient(Integer patientId, Pageable pageable);

    Page<AppointmentResponseDTO> getAppointmentsByDoctor(Integer doctorId, Pageable pageable);

    AppointmentResponseDTO completeAppointment(Integer appointmentId);
}
