package com.cts.hams.pm.exception;

public class DuplicateProfileException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DuplicateProfileException(String message) {
        super(message);
    }
}