package com.acme.ems.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

public class SignInException extends ErrorResponseException {

    private SignInException(HttpStatus status, String message) {
        super(status);
        setDetail(message);
    }

    public static SignInException wrongCredentials() {
        return new SignInException(HttpStatus.UNAUTHORIZED, "The email or password is not correct.");
    }

    public static SignInException waitingForApproval() {
        return new SignInException(HttpStatus.FORBIDDEN, "Your account is waiting for the HR Manager to approve it.");
    }

    public static SignInException accessRemoved() {
        return new SignInException(HttpStatus.FORBIDDEN, "Your account does not have access. Contact the HR Manager.");
    }
}
