// Named differently to avoid clash with Spring Security's AccessDeniedException
package com.cts.hams.medical.exception;

public class MedicalAccessDeniedException extends RuntimeException {
    public MedicalAccessDeniedException(String message) {
        super(message);
    }
}