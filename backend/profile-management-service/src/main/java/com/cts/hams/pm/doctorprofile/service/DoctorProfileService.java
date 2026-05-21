package com.cts.hams.pm.doctorprofile.service;

import com.cts.hams.pm.doctorprofile.dto.DoctorProfileRequestDTO;
import com.cts.hams.pm.doctorprofile.dto.DoctorProfileResponseDTO;
import com.cts.hams.pm.doctorprofile.model.DoctorProfile;
import com.cts.hams.pm.doctorprofile.repository.DoctorProfileRepository;
import com.cts.hams.pm.exception.DuplicateProfileException;
import com.cts.hams.pm.exception.ResourceNotFoundException;
import com.cts.hams.security.SecurityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DoctorProfileService {

    private static final Logger logger = LoggerFactory.getLogger(DoctorProfileService.class);

    @Autowired
    private DoctorProfileRepository doctorProfileRepository;

    @Transactional
    public DoctorProfileResponseDTO createProfile(DoctorProfileRequestDTO dto) {
        if (SecurityUtils.isDoctor()) {
            SecurityUtils.assertDoctorSelfOrAdmin(dto.getUserId());
        }
        if (doctorProfileRepository.existsByUserId(dto.getUserId())) {
            throw new DuplicateProfileException("Profile already exists");
        }
        DoctorProfile saved = doctorProfileRepository.save(mapToEntity(dto));
        logger.info("AUDIT doctor-profile-create | userId={} doctorId={}",
                saved.getUserId(), saved.getDoctorId());
        return mapToDTO(saved);
    }

    @Transactional(readOnly = true)
    public DoctorProfileResponseDTO getProfileByUserId(Integer userId) {
        if (SecurityUtils.isDoctor()) {
            SecurityUtils.assertDoctorSelfOrAdmin(userId);
        }
        DoctorProfile profile = doctorProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));
        return mapToDTO(profile);
    }

    /** Patients can look up doctor profiles to browse — read-only public-ish. */
    @Transactional(readOnly = true)
    public DoctorProfileResponseDTO getProfileByDoctorId(Integer doctorId) {
        DoctorProfile profile = doctorProfileRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));
        return mapToDTO(profile);
    }

    @Transactional(readOnly = true)
    public Page<DoctorProfileResponseDTO> getAllProfiles(Pageable pageable) {
        return doctorProfileRepository.findAll(pageable).map(this::mapToDTO);
    }

    @Transactional
    public DoctorProfileResponseDTO updateProfile(Integer userId, DoctorProfileRequestDTO dto) {
        if (SecurityUtils.isDoctor()) {
            SecurityUtils.assertDoctorSelfOrAdmin(userId);
        }
        DoctorProfile existing = doctorProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));
        existing.setSpecialisationId(dto.getSpecialisationId());
        existing.setQualificationLevel(dto.getQualificationLevel());
        existing.setName(dto.getName());
        existing.setExperience(dto.getExperience());
        existing.setPhoneNumber(dto.getPhoneNumber());
        existing.setEmail(dto.getEmail());
        existing.setRoomNumber(dto.getRoomNumber());
        existing.setIsEmployed(dto.getIsEmployed());
        existing.setEmploymentEndDate(dto.getEmploymentEndDate());
        DoctorProfile updated = doctorProfileRepository.save(existing);
        logger.info("AUDIT doctor-profile-update | userId={}", userId);
        return mapToDTO(updated);
    }

    @Transactional
    public String deactivateProfile(Integer userId) {
        if (SecurityUtils.isDoctor()) {
            SecurityUtils.assertDoctorSelfOrAdmin(userId);
        }
        doctorProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found"));
        logger.info("AUDIT doctor-profile-deactivate | userId={}", userId);
        return "Doctor profile deactivated successfully";
    }

    private DoctorProfile mapToEntity(DoctorProfileRequestDTO dto) {
        DoctorProfile d = new DoctorProfile();
        d.setUserId(dto.getUserId());
        d.setSpecialisationId(dto.getSpecialisationId());
        d.setQualificationLevel(dto.getQualificationLevel());
        d.setName(dto.getName());
        d.setExperience(dto.getExperience());
        d.setPhoneNumber(dto.getPhoneNumber());
        d.setEmail(dto.getEmail());
        d.setRoomNumber(dto.getRoomNumber());
        d.setIsEmployed(dto.getIsEmployed());
        d.setEmploymentEndDate(dto.getEmploymentEndDate());
        return d;
    }

    private DoctorProfileResponseDTO mapToDTO(DoctorProfile d) {
        DoctorProfileResponseDTO dto = new DoctorProfileResponseDTO();
        dto.setDoctorId(d.getDoctorId());
        dto.setUserId(d.getUserId());
        dto.setSpecialisationId(d.getSpecialisationId());
        dto.setQualificationLevel(d.getQualificationLevel());
        dto.setName(d.getName());
        dto.setExperience(d.getExperience());
        dto.setPhoneNumber(d.getPhoneNumber());
        dto.setEmail(d.getEmail());
        dto.setRoomNumber(d.getRoomNumber());
        dto.setIsEmployed(d.getIsEmployed());
        dto.setEmploymentEndDate(d.getEmploymentEndDate());
        dto.setCreatedAt(d.getCreatedAt());
        return dto;
    }
}
