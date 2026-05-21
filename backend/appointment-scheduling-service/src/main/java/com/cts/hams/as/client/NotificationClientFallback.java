package com.cts.hams.as.client;

import com.cts.hams.as.dto.NotificationRequestDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Notifications are best-effort: an outage must not block appointment
 * creation. We log and move on so the appointment workflow stays available.
 */
@Component
public class NotificationClientFallback implements NotificationClient {

    private static final Logger log = LoggerFactory.getLogger(NotificationClientFallback.class);

    @Override
    public void sendNotification(NotificationRequestDTO request) {
        log.warn("notification-service unavailable, dropping notification | type={} patientId={}",
                request.getType(), request.getPatientId());
        // TODO: persist to an outbox table for later retry (production enhancement)
    }
}
