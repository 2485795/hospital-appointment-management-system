package com.cts.hams.pm.doctorprofile.repository;

import com.cts.hams.pm.doctorprofile.model.DoctorProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface DoctorProfileRepository extends JpaRepository<DoctorProfile, Integer> {
    Optional<DoctorProfile> findByUserId(Integer userId);
    boolean existsByUserId(Integer userId);
}