package com.acme.ems.exception;

/** Input the user can fix. {@code field} names it, and the message is written for them. */
public class FieldException extends RuntimeException {

    private final String field;

    public FieldException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
