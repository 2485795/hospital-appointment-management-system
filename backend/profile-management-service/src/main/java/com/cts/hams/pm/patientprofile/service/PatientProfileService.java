package com.cts.hams.pm.patientprofile.service;

import com.cts.hams.pm.exception.DuplicateProfileException;
import com.cts.hams.pm.exception.ResourceNotFoundException;
import com.cts.hams.pm.patientprofile.dto.PatientProfileRequestDTO;
import com.cts.hams.pm.patientprofile.dto.PatientProfileResponseDTO;
import com.cts.hams.pm.patientprofile.model.PatientProfile;
import com.cts.hams.pm.patientprofile.repository.PatientProfileRepository;
import com.cts.hams.security.SecurityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PatientProfileService {

    private static final Logger logger = LoggerFactory.getLogger(PatientProfileService.class);

    @Autowired
    private PatientProfileRepository patientProfileRepository;

    @Transactional
    public PatientProfileResponseDTO createProfile(PatientProfileRequestDTO dto) {
        // A patient may only create their own profile.
        if (SecurityUtils.isPatient()) {
            SecurityUtils.assertSelfOrAdmin(dto.getUserId());
        }
        if (patientProfileRepository.existsByUserId(dto.getUserId())) {
            throw new DuplicateProfileException("Profile already exists");
        }
        PatientProfile saved = patientProfileRepository.save(mapToEntity(dto));
        logger.info("AUDIT patient-profile-create | userId={} patientId={}",
                saved.getUserId(), saved.getPatientId());
        return mapToDTO(saved);
    }

    @Transactional(readOnly = true)
    public PatientProfileResponseDTO getProfileByUserId(Integer userId) {
        if (SecurityUtils.isPatient()) {
            SecurityUtils.assertSelfOrAdmin(userId);
        }
        PatientProfile profile = patientProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
        return mapToDTO(profile);
    }

    @Transactional(readOnly = true)
    public PatientProfileResponseDTO getProfileByPatientId(Integer patientId) {
        PatientProfile profile = patientProfileRepository.findById(patientId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
        if (SecurityUtils.isPatient()) {
            SecurityUtils.assertSelfOrAdmin(profile.getUserId());
        }
        return mapToDTO(profile);
    }

    @Transactional(readOnly = true)
    public Page<PatientProfileResponseDTO> getAllProfiles(Pageable pageable) {
        return patientProfileRepository.findAllByIsActiveTrue(pageable).map(this::mapToDTO);
    }

    @Transactional
    public PatientProfileResponseDTO updateProfile(Integer userId, PatientProfileRequestDTO dto) {
        if (SecurityUtils.isPatient()) {
            SecurityUtils.assertSelfOrAdmin(userId);
        }
        PatientProfile existing = patientProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
        existing.setName(dto.getName());
        existing.setBloodGroup(dto.getBloodGroup());
        existing.setAge(dto.getAge());
        existing.setDateOfBirth(dto.getDateOfBirth());
        existing.setContactDetails(dto.getContactDetails());
        existing.setEmail(dto.getEmail());
        PatientProfile updated = patientProfileRepository.save(existing);
        logger.info("AUDIT patient-profile-update | userId={}", userId);
        return mapToDTO(updated);
    }

    @Transactional
    public String deactivateProfile(Integer userId) {
        if (SecurityUtils.isPatient()) {
            SecurityUtils.assertSelfOrAdmin(userId);
        }
        PatientProfile p = patientProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found"));
        p.setIsActive(false);
        patientProfileRepository.save(p);
        logger.info("AUDIT patient-profile-deactivate | userId={} patientId={}",
                userId, p.getPatientId());
        return "Patient profile deactivated successfully";
    }

    private PatientProfile mapToEntity(PatientProfileRequestDTO dto) {
        PatientProfile p = new PatientProfile();
        p.setUserId(dto.getUserId());
        p.setName(dto.getName());
        p.setBloodGroup(dto.getBloodGroup());
        p.setAge(dto.getAge());
        p.setDateOfBirth(dto.getDateOfBirth());
        p.setContactDetails(dto.getContactDetails());
        p.setEmail(dto.getEmail());
        return p;
    }

    private PatientProfileResponseDTO mapToDTO(PatientProfile p) {
        PatientProfileResponseDTO dto = new PatientProfileResponseDTO();
        dto.setPatientId(p.getPatientId());
        dto.setUserId(p.getUserId());
        dto.setName(p.getName());
        dto.setBloodGroup(p.getBloodGroup());
        dto.setAge(p.getAge());
        dto.setDateOfBirth(p.getDateOfBirth());
        dto.setContactDetails(p.getContactDetails());
        dto.setEmail(p.getEmail());
        dto.setIsActive(p.getIsActive() == null || p.getIsActive());
        dto.setCreatedAt(p.getCreatedAt());
        return dto;
    }
}
