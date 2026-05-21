package com.cts.hams.notificationservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Service
@Slf4j
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String fromEmail;

    @Value("${app.email.enabled:true}")
    private boolean emailEnabled;

    @Async
    public void sendEmail(String toEmail, String subject, String body) {
        if (!emailEnabled) {
            log.debug("Email disabled — skipping send");
            return;
        }
        if (toEmail == null || toEmail.isBlank()) {
            log.debug("Skipping email — no recipient configured");
            return;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(fromEmail);
            msg.setTo(toEmail);
            msg.setSubject(subject);
            msg.setText(body);
            mailSender.send(msg);
            // Don't log full email PII at INFO level — privacy
            log.debug("Email dispatched");
        } catch (Exception e) {
            log.error("Email dispatch failed (check SMTP config / network access to mail host): {}", e.getMessage());
        }
    }

    public String buildPatientEmailBody(String patientName, String doctorName,
                                        String type, String date,
                                        String time, String roomNo) {
        String intro = switch (type) {
            case "APPOINTMENT_BOOKED"    -> "Your appointment with Dr. " + doctorName + " is confirmed.";
            case "APPOINTMENT_CANCELLED" -> "Your appointment with Dr. " + doctorName + " has been cancelled.";
            case "APPOINTMENT_REMINDER"  -> "Reminder: Upcoming appointment with Dr. " + doctorName + ".";
            case "RESCHEDULE_ALERT"      -> "Your appointment with Dr. " + doctorName + " has been rescheduled.";
            default                      -> "You have a new notification from HAMS.";
        };
        return "Dear " + patientName + ",\n\n" + intro + "\n\n"
             + "Appointment Details:\n"
             + "  Date     : " + date + "\n"
             + "  Time     : " + to12h(time) + "\n"
             + "  Room No  : " + (roomNo == null ? "TBD" : roomNo) + "\n\n"
             + "Please arrive 10 minutes before your scheduled time.\n\n"
             + "Thank you,\nHAMS Team";
    }

    public String buildDoctorEmailBody(String doctorName, String patientName,
                                       String type, String date, String time) {
        String intro = switch (type) {
            case "APPOINTMENT_BOOKED"    -> "New appointment scheduled with patient " + patientName + ".";
            case "APPOINTMENT_CANCELLED" -> "Appointment with patient " + patientName + " has been cancelled.";
            case "APPOINTMENT_REMINDER"  -> "Reminder: Appointment with patient " + patientName + ".";
            case "RESCHEDULE_ALERT"      -> "Appointment with patient " + patientName + " has been rescheduled.";
            default                      -> "You have a new notification from HAMS.";
        };
        return "Dear Dr. " + doctorName + ",\n\n" + intro + "\n\n"
             + "  Patient : " + patientName + "\n"
             + "  Date    : " + date        + "\n"
             + "  Time    : " + to12h(time) + "\n\n"
             + "Thank you,\nHAMS Team";
    }

    /**
     * Converts a 24-hour time string (e.g. "09:30") to 12-hour AM/PM format (e.g. "9:30 AM").
     * Returns the original string if parsing fails.
     */
    private String to12h(String time) {
        if (time == null || time.isBlank()) return "";
        try {
            LocalTime lt = LocalTime.parse(time.trim(),
                    DateTimeFormatter.ofPattern("H:mm"));
            return lt.format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH));
        } catch (Exception e) {
            return time;
        }
    }

    public String getSubject(String type) {
        return switch (type) {
            case "APPOINTMENT_BOOKED"    -> "Appointment Confirmed - HAMS";
            case "APPOINTMENT_CANCELLED" -> "Appointment Cancelled - HAMS";
            case "APPOINTMENT_REMINDER"  -> "Appointment Reminder - HAMS";
            case "RESCHEDULE_ALERT"      -> "Appointment Rescheduled - HAMS";
            default                      -> "Notification from HAMS";
        };
    }
}
