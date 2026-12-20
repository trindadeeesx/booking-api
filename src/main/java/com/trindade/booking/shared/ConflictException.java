package com.trindade.booking.shared;

/** The resource already exists. */
public class ConflictException extends ApiException {

    public ConflictException(String code, String message) {
        super(code, message);
    }
}
