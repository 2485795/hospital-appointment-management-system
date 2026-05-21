// ─── MedicalDocument.java ─────────────────────────────────────────────────────
package com.cts.hams.medical.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "MedicalDocuments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MedicalDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "DocumentID")
    private Integer documentId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "HistoryID", nullable = false)
    private MedicalHistory medicalHistory;

    @Column(name = "FileURL", nullable = false, length = 255)
    private String fileUrl;

    // MIME type e.g. application/pdf, image/jpeg
    @Column(name = "FileType", length = 50)
    private String fileType;

    // Medical category e.g. X-Ray, MRI, Blood Report
    @Column(name = "ScanType", length = 50)
    private String scanType;

    @Column(name = "UploadedAt", updatable = false)
    private LocalDateTime uploadedAt;

    @PrePersist
    protected void onCreate() {
        this.uploadedAt = LocalDateTime.now();
    }
}
