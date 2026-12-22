package com.acme.ems.salary;

/** The message is written for the HR Manager; {@code field} names the input to fix. */
public class InvalidSalaryChangeException extends RuntimeException {

    private final String field;

    InvalidSalaryChangeException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
