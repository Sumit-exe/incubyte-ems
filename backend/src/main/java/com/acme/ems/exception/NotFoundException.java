package com.acme.ems.exception;

public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }

    public static NotFoundException employee() {
        return new NotFoundException("This employee does not exist.");
    }

    public static NotFoundException account() {
        return new NotFoundException("This account does not exist.");
    }
}
