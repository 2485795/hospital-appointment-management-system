package com.cts.hams.notificationservice.client;

import com.cts.hams.notificationservice.dto.DoctorDTO;
import com.cts.hams.notificationservice.dto.PatientDTO;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ProfileClientFallbackTest {

    private final ProfileClientFallback fallback = new ProfileClientFallback();

    @Test
    void getDoctorById_returnsPlaceholder() {
        DoctorDTO doc = fallback.getDoctorById(99L);
        assertThat(doc.getDoctorId()).isEqualTo(99L);
        assertThat(doc.getName()).isNotBlank();
        // No email — we won't try to deliver to a fake address
        assertThat(doc.getEmail()).isNull();
    }

    @Test
    void getPatientById_returnsPlaceholder() {
        PatientDTO p = fallback.getPatientById(42L);
        assertThat(p.getPatientId()).isEqualTo(42L);
        assertThat(p.getName()).isNotBlank();
        assertThat(p.getEmail()).isNull();
    }
}
