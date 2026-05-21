package com.cts.hams.medical.service;

import com.cts.hams.medical.dto.FileUploadResponse;
import com.cts.hams.medical.dto.MedicalDocumentResponse;
import com.cts.hams.medical.exception.ResourceNotFoundException;
import com.cts.hams.medical.model.MedicalDocument;
import com.cts.hams.medical.model.MedicalHistory;
import com.cts.hams.medical.repository.MedicalDocumentRepository;
import com.cts.hams.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MedicalDocumentService {

    private final MedicalDocumentRepository documentRepository;
    private final MedicalHistoryService     historyService;
    private final FileStorageService        fileStorageService;

    @Transactional
    public FileUploadResponse uploadDocument(Integer historyId, MultipartFile file, String scanType) {
        // Reuse the readable-check, but also confirm caller is the owning doctor.
        MedicalHistory history = historyService.loadAndAssertReadable(historyId);
        if (!SecurityUtils.isAdmin()) {
            SecurityUtils.assertDoctorSelfOrAdmin(history.getDoctorId());
        }

        String fileUrl = fileStorageService.storeFile(file);

        MedicalDocument document = MedicalDocument.builder()
                .medicalHistory(history)
                .fileUrl(fileUrl)
                .fileType(file.getContentType())
                .scanType(scanType)
                .build();

        MedicalDocument saved = documentRepository.save(document);
        log.info("AUDIT document-upload | docId={} historyId={}",
                saved.getDocumentId(), historyId);

        return FileUploadResponse.builder()
                .documentId(saved.getDocumentId())
                .fileName(file.getOriginalFilename())
                .fileUrl(saved.getFileUrl())
                .fileType(saved.getFileType())
                .scanType(saved.getScanType())
                .message("File uploaded successfully")
                .build();
    }

    @Transactional(readOnly = true)
    public Resource downloadDocument(Integer documentId) {
        MedicalDocument document = loadAndAssertReadable(documentId);
        return fileStorageService.loadFileAsResource(document.getFileUrl());
    }

    @Transactional(readOnly = true)
    public MedicalDocument getDocumentEntity(Integer documentId) {
        return loadAndAssertReadable(documentId);
    }

    @Transactional(readOnly = true)
    public List<MedicalDocumentResponse> getDocumentsByHistoryId(Integer historyId) {
        // Will throw 403 if caller cannot read this history
        historyService.loadAndAssertReadable(historyId);
        return documentRepository.findByMedicalHistory_HistoryId(historyId)
                .stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Transactional
    public void deleteDocument(Integer documentId) {
        MedicalDocument doc = loadAndAssertReadable(documentId);
        // Only owning doctor or admin can delete
        if (!SecurityUtils.isAdmin()) {
            SecurityUtils.assertDoctorSelfOrAdmin(doc.getMedicalHistory().getDoctorId());
        }
        fileStorageService.deleteFile(doc.getFileUrl());
        documentRepository.delete(doc);
        log.info("AUDIT document-delete | docId={}", documentId);
    }

    private MedicalDocument loadAndAssertReadable(Integer documentId) {
        MedicalDocument doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found"));
        MedicalHistory h = doc.getMedicalHistory();
        if (h == null) {
            throw new AccessDeniedException("Orphaned document");
        }
        // Re-use shared check on the parent history
        historyService.loadAndAssertReadable(h.getHistoryId());
        return doc;
    }

    private MedicalDocumentResponse mapToResponse(MedicalDocument d) {
        return MedicalDocumentResponse.builder()
                .documentId(d.getDocumentId())
                .historyId(d.getMedicalHistory().getHistoryId())
                .fileUrl(d.getFileUrl())
                .fileType(d.getFileType())
                .scanType(d.getScanType())
                .uploadedAt(d.getUploadedAt())
                .build();
    }
}
