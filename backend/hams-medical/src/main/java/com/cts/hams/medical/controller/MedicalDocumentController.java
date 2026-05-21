package com.cts.hams.medical.controller;

import com.cts.hams.medical.dto.ApiResponse;
import com.cts.hams.medical.dto.FileUploadResponse;
import com.cts.hams.medical.dto.MedicalDocumentResponse;
import com.cts.hams.medical.model.MedicalDocument;
import com.cts.hams.medical.service.MedicalDocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class MedicalDocumentController {

    private final MedicalDocumentService documentService;

    @PostMapping("/upload/{historyId}")
    @PreAuthorize("hasRole('DOCTOR')")
    public ResponseEntity<ApiResponse<FileUploadResponse>> uploadDocument(
            @PathVariable Integer historyId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "scanType", defaultValue = "General") String scanType) {

        FileUploadResponse response = documentService.uploadDocument(historyId, file, scanType);
        return ResponseEntity.ok(ApiResponse.success("Document uploaded successfully", response));
    }

    @GetMapping("/{documentId}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'PATIENT', 'ADMIN')")
    public ResponseEntity<Resource> downloadDocument(@PathVariable Integer documentId) {

        MedicalDocument doc = documentService.getDocumentEntity(documentId);
        Resource resource   = documentService.downloadDocument(documentId);

        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(
                    doc.getFileType() != null ? doc.getFileType() : "application/octet-stream");
        } catch (Exception e) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }

        // Use 'attachment' so browsers don't render arbitrary HTML/scripts inline
        String safeName = sanitize(resource.getFilename());

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + safeName + "\"")
                .header("X-Content-Type-Options", "nosniff")
                .body(resource);
    }

    @GetMapping("/history/{historyId}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'PATIENT', 'ADMIN')")
    public ResponseEntity<ApiResponse<List<MedicalDocumentResponse>>> getDocumentsByHistory(
            @PathVariable Integer historyId) {
        return ResponseEntity.ok(
                ApiResponse.success("Documents fetched",
                        documentService.getDocumentsByHistoryId(historyId)));
    }

    @DeleteMapping("/{documentId}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteDocument(@PathVariable Integer documentId) {
        documentService.deleteDocument(documentId);
        return ResponseEntity.ok(ApiResponse.success("Document deleted successfully", null));
    }

    private String sanitize(String name) {
        if (name == null) return "document";
        return name.replaceAll("[\\r\\n\"\\\\/]", "_");
    }
}
