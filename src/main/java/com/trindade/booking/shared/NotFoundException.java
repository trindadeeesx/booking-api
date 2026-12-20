package com.trindade.booking.shared;

/** Requested resource does not exist. */
public class NotFoundException extends ApiException {

    public NotFoundException(String code, String message) {
        super(code, message);
    }
}
