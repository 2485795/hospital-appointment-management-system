package com.cts.hams.pm.patientprofile;

import com.cts.hams.pm.exception.DuplicateProfileException;
import com.cts.hams.pm.exception.ResourceNotFoundException;
import com.cts.hams.pm.patientprofile.dto.PatientProfileRequestDTO;
import com.cts.hams.pm.patientprofile.dto.PatientProfileResponseDTO;
import com.cts.hams.pm.patientprofile.model.PatientProfile;
import com.cts.hams.pm.patientprofile.repository.PatientProfileRepository;
import com.cts.hams.pm.patientprofile.service.PatientProfileService;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PatientProfileServiceTest {

    @Mock private PatientProfileRepository patientProfileRepository;
    @InjectMocks private PatientProfileService patientProfileService;

    private PatientProfile patient;
    private PatientProfileRequestDTO requestDTO;

    @BeforeEach
    void setUp() {
        // Authenticate as ADMIN to bypass ownership checks for these unit tests
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "1", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));

        patient = new PatientProfile();
        patient.setPatientId(1); patient.setUserId(1);
        patient.setName("Ravi Kumar"); patient.setBloodGroup("O+");
        patient.setAge(28);
        patient.setDateOfBirth(LocalDate.of(1995, 6, 15));
        patient.setContactDetails("9876543210");

        requestDTO = new PatientProfileRequestDTO();
        requestDTO.setUserId(1); requestDTO.setName("Ravi Kumar");
        requestDTO.setBloodGroup("O+"); requestDTO.setAge(28);
        requestDTO.setDateOfBirth(LocalDate.of(1995, 6, 15));
        requestDTO.setContactDetails("9876543210");
    }

    @AfterEach void clear() { SecurityContextHolder.clearContext(); }

    @Test
    void createProfile_success() {
        when(patientProfileRepository.existsByUserId(1)).thenReturn(false);
        when(patientProfileRepository.save(any())).thenReturn(patient);

        PatientProfileResponseDTO response = patientProfileService.createProfile(requestDTO);

        assertNotNull(response);
        assertEquals("Ravi Kumar", response.getName());
        verify(patientProfileRepository).save(any());
    }

    @Test
    void createProfile_duplicate_throws() {
        when(patientProfileRepository.existsByUserId(1)).thenReturn(true);
        assertThrows(DuplicateProfileException.class,
                () -> patientProfileService.createProfile(requestDTO));
        verify(patientProfileRepository, never()).save(any());
    }

    @Test
    void getProfileByUserId_success() {
        when(patientProfileRepository.findByUserId(1)).thenReturn(Optional.of(patient));
        assertEquals("Ravi Kumar", patientProfileService.getProfileByUserId(1).getName());
    }

    @Test
    void getProfileByUserId_notFound() {
        when(patientProfileRepository.findByUserId(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> patientProfileService.getProfileByUserId(99));
    }

    @Test
    void updateProfile_success() {
        when(patientProfileRepository.findByUserId(1)).thenReturn(Optional.of(patient));
        when(patientProfileRepository.save(any())).thenReturn(patient);
        assertNotNull(patientProfileService.updateProfile(1, requestDTO));
    }

    @Test
    void deactivateProfile_success() {
        when(patientProfileRepository.findByUserId(1)).thenReturn(Optional.of(patient));
        assertTrue(patientProfileService.deactivateProfile(1).contains("deactivated"));
    }
}
