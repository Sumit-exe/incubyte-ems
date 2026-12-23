package com.acme.ems.model;

/** Which of an employee's unique values already belong to someone else. */
public record TakenIdentifiers(boolean codeTaken, boolean emailTaken) {
}
