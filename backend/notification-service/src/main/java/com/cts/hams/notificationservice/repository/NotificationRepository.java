package com.cts.hams.notificationservice.repository;

import com.cts.hams.notificationservice.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByPatientId(Long patientId, Pageable pageable);
    List<Notification> findByPatientIdAndStatus(Long patientId, String status);
    Long countByPatientIdAndStatus(Long patientId, String status);
    long countByStatus(String status);

    Page<Notification> findByDoctorId(Long doctorId, Pageable pageable);
    List<Notification> findByDoctorIdAndStatus(Long doctorId, String status);
    Long countByDoctorIdAndStatus(Long doctorId, String status);

    /** Single UPDATE statement for marking patient notifications read — much
     *  cheaper than fetch + N saves. */
    @Modifying
    @Query("UPDATE Notification n SET n.status = 'READ' " +
           "WHERE n.patientId = :patientId AND n.status = 'UNREAD'")
    int markAllReadForPatient(@Param("patientId") Long patientId);

    @Modifying
    @Query("UPDATE Notification n SET n.status = 'READ' " +
           "WHERE n.doctorId = :doctorId AND n.status = 'UNREAD'")
    int markAllReadForDoctor(@Param("doctorId") Long doctorId);
}
