package com.cts.hams.pm.doctorprofile.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "doctor_profiles")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DoctorProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "doctor_id")
    private Integer doctorId;

    @Column(name = "user_id")
    private Integer userId;

    @Column(name = "specialisation_id")
    private Integer specialisationId;

    @Column(name = "qualification_level", length = 20)
    private String qualificationLevel;

    @Column(name = "name", length = 100)
    private String name;

    @Column(name = "experience")
    private Integer experience;

    @Column(name = "phone_number", length = 20)
    private String phoneNumber;

    @Column(name = "email", length = 100)
    private String email;

    @Column(name = "room_number", length = 20)
    private String roomNumber;

    @Column(name = "is_employed")
    private Boolean isEmployed;

    @Column(name = "employment_end_date")
    private LocalDate employmentEndDate;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}