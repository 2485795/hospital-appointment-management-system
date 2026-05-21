package com.cts.hams.medical.repository;

import com.cts.hams.medical.model.MedicalHistory;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface MedicalHistoryRepository extends JpaRepository<MedicalHistory, Integer> {

    /** Eagerly fetches associated documents in a single LEFT JOIN — avoids
     *  LazyInitializationException when open-in-view is disabled. */
    @EntityGraph(attributePaths = {"documents"})
    List<MedicalHistory> findByPatientIdOrderByDateOfVisitDesc(Integer patientId);

    @EntityGraph(attributePaths = {"documents"})
    List<MedicalHistory> findByDoctorIdOrderByDateOfVisitDesc(Integer doctorId);

    List<MedicalHistory> findByAppointmentId(Integer appointmentId);
}