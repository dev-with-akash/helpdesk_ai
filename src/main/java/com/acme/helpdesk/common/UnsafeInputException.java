package com.acme.helpdesk.common;

public class UnsafeInputException extends RuntimeException {
    public UnsafeInputException(String message) {
        super(message);
    }
}
