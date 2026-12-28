package com.stratlab.app.service;

/** Потребителят е подал непозволени данни. Съобщението е предназначено за него. */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
