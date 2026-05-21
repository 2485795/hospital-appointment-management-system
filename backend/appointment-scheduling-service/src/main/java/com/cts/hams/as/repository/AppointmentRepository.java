package com.cts.hams.as.repository;

import com.cts.hams.as.entity.Appointment;
import com.cts.hams.as.enums.AppointmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Integer> {

    Page<Appointment> findByPatientId(Integer patientId, Pageable pageable);
    Page<Appointment> findByDoctorId(Integer doctorId, Pageable pageable);

    List<Appointment> findByPatientIdAndStatus(Integer patientId, AppointmentStatus status);

    boolean existsBySlotIdAndStatus(Integer slotId, AppointmentStatus status);
}
