package com.cts.hams.medical.dto;

import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MedicalDocumentResponse {

    private Integer documentId;
    private Integer historyId;
    private String fileUrl;
    private String fileType;
    private String scanType;
    private LocalDateTime uploadedAt;
}