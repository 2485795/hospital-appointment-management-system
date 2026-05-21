package com.cts.hams.pm.doctorprofile.service;

import com.cts.hams.pm.exception.ResourceNotFoundException;
import com.cts.hams.pm.doctorprofile.dto.SpecialisationResponseDTO;
import com.cts.hams.pm.doctorprofile.model.Specialisation;
import com.cts.hams.pm.doctorprofile.repository.SpecialisationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class SpecialisationService {

    private static final Logger logger = LoggerFactory.getLogger(SpecialisationService.class);

    @Autowired
    private SpecialisationRepository specialisationRepository;

    public List<SpecialisationResponseDTO> getAllSpecialisations() {
        logger.info("Fetching all specialisations");
        return specialisationRepository.findAll()
            .stream().map(this::mapToDTO).collect(Collectors.toList());
    }

    public SpecialisationResponseDTO getSpecialisationById(Integer id) {
        logger.info("Fetching specialisation with ID: {}", id);
        Optional<Specialisation> optional = specialisationRepository.findById(id);
        if (!optional.isPresent()) {
            logger.error("Specialisation not found with ID: {}", id);
            throw new ResourceNotFoundException("Specialisation not found with ID: " + id);
        }
        return mapToDTO(optional.get());
    }

    public SpecialisationResponseDTO addSpecialisation(Specialisation specialisation) {
        logger.info("Adding new specialisation: {}", specialisation.getName());
        Specialisation saved = specialisationRepository.save(specialisation);
        logger.info("Specialisation added with ID: {}", saved.getSpecialisationId());
        return mapToDTO(saved);
    }

    private SpecialisationResponseDTO mapToDTO(Specialisation s) {
        SpecialisationResponseDTO dto = new SpecialisationResponseDTO();
        dto.setSpecialisationId(s.getSpecialisationId());
        dto.setName(s.getName());
        dto.setDescription(s.getDescription());
        return dto;
    }
}