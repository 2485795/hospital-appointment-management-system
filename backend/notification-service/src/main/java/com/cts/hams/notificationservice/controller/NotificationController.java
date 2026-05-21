package com.cts.hams.notificationservice.controller;

import com.cts.hams.notificationservice.dto.NotificationRequestDTO;
import com.cts.hams.notificationservice.dto.NotificationResponseDTO;
import com.cts.hams.notificationservice.service.NotificationService;
import com.cts.hams.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Notification API")
public class NotificationController {

    private final NotificationService notificationService;

    @Operation(summary = "Send notification (internal)")
    @PreAuthorize("hasAnyRole('PATIENT','DOCTOR','ADMIN')")
    @PostMapping("/send")
    public ResponseEntity<NotificationResponseDTO> send(
            @Valid @RequestBody NotificationRequestDTO req) {
        return new ResponseEntity<>(
                notificationService.createNotification(req),
                HttpStatus.CREATED);
    }

    // ── Patient endpoints ──

    @PreAuthorize("hasAnyRole('PATIENT','ADMIN')")
    @GetMapping("/patient/{patientId}")
    public ResponseEntity<Page<NotificationResponseDTO>> getByPatient(
            @PathVariable Long patientId,
            @PageableDefault(size = 20) Pageable pageable) {
        if (SecurityUtils.isPatient()) SecurityUtils.assertSelfOrAdmin(patientId);
        return ResponseEntity.ok(
                notificationService.getNotificationsByPatient(patientId, pageable));
    }

    @PreAuthorize("hasAnyRole('PATIENT','ADMIN')")
    @GetMapping("/patient/unread/{patientId}")
    public ResponseEntity<java.util.List<NotificationResponseDTO>> getUnreadByPatient(
            @PathVariable Long patientId) {
        if (SecurityUtils.isPatient()) SecurityUtils.assertSelfOrAdmin(patientId);
        return ResponseEntity.ok(notificationService.getUnreadNotifications(patientId));
    }

    @PreAuthorize("hasAnyRole('PATIENT','ADMIN')")
    @GetMapping("/patient/unread/count/{patientId}")
    public ResponseEntity<Long> getUnreadCountByPatient(@PathVariable Long patientId) {
        if (SecurityUtils.isPatient()) SecurityUtils.assertSelfOrAdmin(patientId);
        return ResponseEntity.ok(notificationService.getUnreadCount(patientId));
    }

    @PreAuthorize("hasAnyRole('PATIENT','ADMIN')")
    @PatchMapping("/patient/read-all/{patientId}")
    public ResponseEntity<String> markAllReadForPatient(@PathVariable Long patientId) {
        if (SecurityUtils.isPatient()) SecurityUtils.assertSelfOrAdmin(patientId);
        int updated = notificationService.markAllAsRead(patientId);
        return ResponseEntity.ok(updated + " notifications marked as read");
    }

    // ── Doctor endpoints ──

    @PreAuthorize("hasAnyRole('DOCTOR','ADMIN')")
    @GetMapping("/doctor/{doctorId}")
    public ResponseEntity<Page<NotificationResponseDTO>> getByDoctor(
            @PathVariable Long doctorId,
            @PageableDefault(size = 20) Pageable pageable) {
        if (SecurityUtils.isDoctor())
            SecurityUtils.assertDoctorSelfOrAdmin(doctorId == null ? null : doctorId.intValue());
        return ResponseEntity.ok(
                notificationService.getNotificationsByDoctor(doctorId, pageable));
    }

    @PreAuthorize("hasAnyRole('DOCTOR','ADMIN')")
    @GetMapping("/doctor/unread/{doctorId}")
    public ResponseEntity<java.util.List<NotificationResponseDTO>> getUnreadByDoctor(
            @PathVariable Long doctorId) {
        if (SecurityUtils.isDoctor())
            SecurityUtils.assertDoctorSelfOrAdmin(doctorId.intValue());
        return ResponseEntity.ok(notificationService.getUnreadNotificationsForDoctor(doctorId));
    }

    @PreAuthorize("hasAnyRole('DOCTOR','ADMIN')")
    @GetMapping("/doctor/unread/count/{doctorId}")
    public ResponseEntity<Long> getUnreadCountByDoctor(@PathVariable Long doctorId) {
        if (SecurityUtils.isDoctor())
            SecurityUtils.assertDoctorSelfOrAdmin(doctorId.intValue());
        return ResponseEntity.ok(notificationService.getUnreadCountForDoctor(doctorId));
    }

    @PreAuthorize("hasAnyRole('DOCTOR','ADMIN')")
    @PatchMapping("/doctor/read-all/{doctorId}")
    public ResponseEntity<String> markAllReadForDoctor(@PathVariable Long doctorId) {
        if (SecurityUtils.isDoctor())
            SecurityUtils.assertDoctorSelfOrAdmin(doctorId.intValue());
        int updated = notificationService.markAllAsReadForDoctor(doctorId);
        return ResponseEntity.ok(updated + " notifications marked as read");
    }

    // ── Common ──

    @PreAuthorize("hasAnyRole('PATIENT','DOCTOR','ADMIN')")
    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<NotificationResponseDTO> markAsRead(
            @PathVariable Long notificationId) {
        return ResponseEntity.ok(notificationService.markAsRead(notificationId));
    }

    /**
     * Diagnostics-grade fetch — returns every notification whose
     * patient_id OR doctor_id matches any of the supplied ids. Lets the
     * doctor / patient UIs fall back when their profile id differs from
     * what was persisted on the notification row.
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/_any")
    public ResponseEntity<java.util.List<NotificationResponseDTO>> anyMatching(
            @RequestParam(required = false) java.util.List<Long> ids) {
        if (ids == null || ids.isEmpty()) return ResponseEntity.ok(java.util.List.of());
        return ResponseEntity.ok(notificationService.findByAnyId(ids));
    }

    // ── Admin only ──

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{notificationId}")
    public ResponseEntity<String> delete(@PathVariable Long notificationId) {
        notificationService.deleteNotification(notificationId);
        return ResponseEntity.ok("Notification deleted successfully");
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/all")
    public ResponseEntity<Page<NotificationResponseDTO>> getAll(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(notificationService.getAllNotifications(pageable));
    }

    /** Diagnostics summary — Admin only. */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/_diag/summary")
    public ResponseEntity<java.util.Map<String, Object>> diagSummary() {
        Page<NotificationResponseDTO> all = notificationService.getAllNotifications(
                org.springframework.data.domain.PageRequest.of(0, 1));
        long total  = all.getTotalElements();
        long unread = notificationService.countAllUnread();
        return ResponseEntity.ok(java.util.Map.of(
                "total",  total,
                "unread", unread
        ));
    }
}
