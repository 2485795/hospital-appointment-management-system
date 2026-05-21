package com.cts.hams.pm.patientprofile.repository;

import com.cts.hams.pm.patientprofile.model.PatientProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface PatientProfileRepository extends JpaRepository<PatientProfile, Integer> {
    Optional<PatientProfile> findByUserId(Integer userId);
    boolean existsByUserId(Integer userId);
    Page<PatientProfile> findAllByIsActiveTrue(Pageable pageable);

    @Modifying
    @Query("UPDATE PatientProfile p SET p.isActive = true WHERE p.isActive = false OR p.isActive IS NULL")
    int resetIsActiveForAll();
}