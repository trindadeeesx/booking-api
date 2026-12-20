package com.trindade.booking.shared;

/** A business rule rejected the operation. */
public class BusinessRuleException extends ApiException {

    public BusinessRuleException(String code, String message) {
        super(code, message);
    }
}
