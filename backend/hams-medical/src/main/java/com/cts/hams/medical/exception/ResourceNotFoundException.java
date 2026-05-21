// ─── ResourceNotFoundException.java ───────────────────────────────────────────
package com.cts.hams.medical.exception;

public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}