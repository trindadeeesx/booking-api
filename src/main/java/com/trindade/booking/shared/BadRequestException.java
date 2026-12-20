package com.trindade.booking.shared;

/** The request is malformed. */
public class BadRequestException extends ApiException {

    public BadRequestException(String code, String message) {
        super(code, message);
    }
}
