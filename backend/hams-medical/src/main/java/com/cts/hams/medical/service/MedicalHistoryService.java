package com.cts.hams.medical.service;

import com.cts.hams.medical.dto.MedicalDocumentResponse;
import com.cts.hams.medical.dto.MedicalHistoryRequest;
import com.cts.hams.medical.dto.MedicalHistoryResponse;
import com.cts.hams.medical.exception.ResourceNotFoundException;
import com.cts.hams.medical.model.MedicalHistory;
import com.cts.hams.medical.repository.MedicalHistoryRepository;
import com.cts.hams.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MedicalHistoryService {

    private final MedicalHistoryRepository historyRepository;

    @Transactional
    public MedicalHistoryResponse createHistory(MedicalHistoryRequest req) {
        // Doctor can only create records under their own doctorId
        SecurityUtils.assertDoctorSelfOrAdmin(req.getDoctorId());

        MedicalHistory history = MedicalHistory.builder()
                .patientId(req.getPatientId())
                .doctorId(req.getDoctorId())
                .appointmentId(req.getAppointmentId())
                .symptoms(req.getSymptoms())
                .diagnosis(req.getDiagnosis())
                .notes(req.getNotes())
                .followUpDate(req.getFollowUpDate())
                .dateOfVisit(req.getDateOfVisit())
                .build();

        MedicalHistory saved = historyRepository.save(history);
        log.info("AUDIT history-create | historyId={} patientId={} doctorId={}",
                saved.getHistoryId(), saved.getPatientId(), saved.getDoctorId());
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public MedicalHistoryResponse getHistoryById(Integer historyId) {
        MedicalHistory h = loadAndAssertReadable(historyId);
        return mapToResponse(h);
    }

    @Transactional(readOnly = true)
    public List<MedicalHistoryResponse> getHistoryByPatientId(Integer patientId) {
        // Patient may only view their own; doctors and admins may view any.
        if (SecurityUtils.isPatient()) {
            SecurityUtils.assertSelfOrAdmin(patientId);
        }
        return historyRepository.findByPatientIdOrderByDateOfVisitDesc(patientId)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<MedicalHistoryResponse> getHistoryByDoctorId(Integer doctorId) {
        if (SecurityUtils.isDoctor()) {
            SecurityUtils.assertDoctorSelfOrAdmin(doctorId);
        }
        return historyRepository.findByDoctorIdOrderByDateOfVisitDesc(doctorId)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Transactional
    public MedicalHistoryResponse updateHistory(Integer historyId, MedicalHistoryRequest req) {
        MedicalHistory history = historyRepository.findById(historyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Medical history not found"));
        // Only the doctor who owns the record (or admin) can update it.
        SecurityUtils.assertDoctorSelfOrAdmin(history.getDoctorId());

        history.setSymptoms(req.getSymptoms());
        history.setDiagnosis(req.getDiagnosis());
        history.setNotes(req.getNotes());
        history.setFollowUpDate(req.getFollowUpDate());
        history.setDateOfVisit(req.getDateOfVisit());

        MedicalHistory saved = historyRepository.save(history);
        log.info("AUDIT history-update | historyId={}", saved.getHistoryId());
        return mapToResponse(saved);
    }

    @Transactional
    public void deleteHistory(Integer historyId) {
        MedicalHistory history = historyRepository.findById(historyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Medical history not found"));
        // Controller already restricts to ADMIN, but double-check.
        if (!SecurityUtils.isAdmin()) {
            throw new AccessDeniedException("Only admins can delete medical history");
        }
        historyRepository.delete(history);
        log.info("AUDIT history-delete | historyId={}", historyId);
    }

    /**
     * Loads a history record and asserts the current user can read it.
     * Used by both history- and document-related endpoints.
     */
    public MedicalHistory loadAndAssertReadable(Integer historyId) {
        MedicalHistory h = historyRepository.findById(historyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Medical history not found"));
        if (SecurityUtils.isAdmin()) return h;
        if (SecurityUtils.isPatient()) {
            SecurityUtils.assertSelfOrAdmin(h.getPatientId());
            return h;
        }
        if (SecurityUtils.isDoctor()) {
            SecurityUtils.assertDoctorSelfOrAdmin(h.getDoctorId());
            return h;
        }
        throw new AccessDeniedException("Not allowed");
    }

    private MedicalHistoryResponse mapToResponse(MedicalHistory h) {
        List<MedicalDocumentResponse> docs = null;
        if (h.getDocuments() != null) {
            docs = h.getDocuments().stream()
                    .map(doc -> MedicalDocumentResponse.builder()
                            .documentId(doc.getDocumentId())
                            .historyId(h.getHistoryId())
                            .fileUrl(doc.getFileUrl())
                            .fileType(doc.getFileType())
                            .scanType(doc.getScanType())
                            .uploadedAt(doc.getUploadedAt())
                            .build())
                    .collect(Collectors.toList());
        }
        return MedicalHistoryResponse.builder()
                .historyId(h.getHistoryId())
                .patientId(h.getPatientId())
                .doctorId(h.getDoctorId())
                .appointmentId(h.getAppointmentId())
                .symptoms(h.getSymptoms())
                .diagnosis(h.getDiagnosis())
                .notes(h.getNotes())
                .followUpDate(h.getFollowUpDate())
                .dateOfVisit(h.getDateOfVisit())
                .createdAt(h.getCreatedAt())
                .documents(docs)
                .build();
    }
}
