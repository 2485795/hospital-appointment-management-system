package com.cts.hams.notificationservice.exception;

// Thrown when a notification ID does not exist in the database
public class NotificationNotFoundException extends RuntimeException {


	public NotificationNotFoundException(Long id) {
        super("Notification not found with ID: " + id);
    }

    public NotificationNotFoundException(String message) {
        super(message);
    }
}