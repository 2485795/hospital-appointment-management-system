package com.cts.hams.notificationservice.client;

import com.cts.hams.notificationservice.dto.DoctorDTO;
import com.cts.hams.notificationservice.dto.PatientDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Fallback used when profile-management-service is unreachable.
 * We return a placeholder name with no email — the notification still
 * persists to DB, but we don't attempt to deliver an email to a fake address.
 */
@Component
public class ProfileClientFallback implements ProfileClient {

    private static final Logger log = LoggerFactory.getLogger(ProfileClientFallback.class);

    @Override
    public DoctorDTO getDoctorById(Long id) {
        log.warn("profile-management-service unreachable for doctorId={}", id);
        return DoctorDTO.builder()
                .doctorId(id)
                .name("Doctor")
                .email(null)
                .build();
    }

    @Override
    public PatientDTO getPatientById(Long id) {
        log.warn("profile-management-service unreachable for patientId={}", id);
        return PatientDTO.builder()
                .patientId(id)
                .name("Patient")
                .email(null)
                .build();
    }
}
