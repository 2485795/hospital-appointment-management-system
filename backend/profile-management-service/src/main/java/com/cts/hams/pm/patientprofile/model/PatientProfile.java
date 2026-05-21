package com.cts.hams.pm.patientprofile.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "patient_profiles")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PatientProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "patient_id")
    private Integer patientId;

    @Column(name = "user_id")
    private Integer userId;

    @Column(name = "name", length = 100)
    private String name;

    @Column(name = "blood_group", length = 20)
    private String bloodGroup;

    @Column(name = "age")
    private Integer age;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "contact_details", length = 255)
    private String contactDetails;

    // ADDED — email field for notification service
    @Column(name = "email", length = 100)
    private String email;

    @Column(name = "is_active", columnDefinition = "TINYINT(1) NOT NULL DEFAULT 1")
    private Boolean isActive = true;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (isActive == null) isActive = true;
        createdAt = LocalDateTime.now();
    }
}