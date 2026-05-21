package com.cts.hams.medical.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FileUploadResponse {

    private Integer documentId;
    private String fileName;
    private String fileUrl;
    private String fileType;
    private String scanType;
    private String message;
}

