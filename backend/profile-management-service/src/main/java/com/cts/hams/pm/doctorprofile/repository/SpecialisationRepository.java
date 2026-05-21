package com.cts.hams.pm.doctorprofile.repository;

import com.cts.hams.pm.doctorprofile.model.Specialisation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SpecialisationRepository extends JpaRepository<Specialisation, Integer> {
}