package com.acme.ems.account;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

class SignInException extends ErrorResponseException {

    private SignInException(HttpStatus status, String message) {
        super(status);
        setDetail(message);
    }

    static SignInException wrongCredentials() {
        return new SignInException(HttpStatus.UNAUTHORIZED, "The email or password is not correct.");
    }

    static SignInException waitingForApproval() {
        return new SignInException(HttpStatus.FORBIDDEN, "Your account is waiting for the HR Manager to approve it.");
    }

    static SignInException accessRemoved() {
        return new SignInException(HttpStatus.FORBIDDEN, "Your account does not have access. Contact the HR Manager.");
    }
}
