package com.cts.hams.pm.doctorprofile;

import com.cts.hams.pm.doctorprofile.dto.DoctorProfileRequestDTO;
import com.cts.hams.pm.doctorprofile.dto.DoctorProfileResponseDTO;
import com.cts.hams.pm.doctorprofile.model.DoctorProfile;
import com.cts.hams.pm.doctorprofile.repository.DoctorProfileRepository;
import com.cts.hams.pm.doctorprofile.service.DoctorProfileService;
import com.cts.hams.pm.exception.DuplicateProfileException;
import com.cts.hams.pm.exception.ResourceNotFoundException;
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

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DoctorProfileServiceTest {

    @Mock private DoctorProfileRepository doctorProfileRepository;
    @InjectMocks private DoctorProfileService doctorProfileService;

    private DoctorProfile doctor;
    private DoctorProfileRequestDTO requestDTO;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "1", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));

        doctor = new DoctorProfile();
        doctor.setDoctorId(1); doctor.setUserId(2); doctor.setName("Dr. Priya");
        doctor.setSpecialisationId(1); doctor.setQualificationLevel("MD");
        doctor.setExperience(10); doctor.setPhoneNumber("9876500000");
        doctor.setEmail("priya@hospital.com"); doctor.setIsEmployed(true);

        requestDTO = new DoctorProfileRequestDTO();
        requestDTO.setUserId(2); requestDTO.setName("Dr. Priya");
        requestDTO.setSpecialisationId(1); requestDTO.setQualificationLevel("MD");
        requestDTO.setExperience(10); requestDTO.setPhoneNumber("9876500000");
        requestDTO.setEmail("priya@hospital.com"); requestDTO.setIsEmployed(true);
    }

    @AfterEach void clear() { SecurityContextHolder.clearContext(); }

    @Test
    void createProfile_success() {
        when(doctorProfileRepository.existsByUserId(2)).thenReturn(false);
        when(doctorProfileRepository.save(any())).thenReturn(doctor);
        DoctorProfileResponseDTO response = doctorProfileService.createProfile(requestDTO);
        assertEquals("Dr. Priya", response.getName());
    }

    @Test
    void createProfile_duplicate_throws() {
        when(doctorProfileRepository.existsByUserId(2)).thenReturn(true);
        assertThrows(DuplicateProfileException.class,
                () -> doctorProfileService.createProfile(requestDTO));
    }

    @Test
    void getProfileByUserId_success() {
        when(doctorProfileRepository.findByUserId(2)).thenReturn(Optional.of(doctor));
        assertEquals("Dr. Priya", doctorProfileService.getProfileByUserId(2).getName());
    }

    @Test
    void getProfileByUserId_notFound() {
        when(doctorProfileRepository.findByUserId(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> doctorProfileService.getProfileByUserId(99));
    }

    @Test
    void updateProfile_success() {
        when(doctorProfileRepository.findByUserId(2)).thenReturn(Optional.of(doctor));
        when(doctorProfileRepository.save(any())).thenReturn(doctor);
        assertNotNull(doctorProfileService.updateProfile(2, requestDTO));
    }
}
