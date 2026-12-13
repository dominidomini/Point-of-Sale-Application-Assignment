package com.pos.exception;

/** A rule was broken (empty cart, not enough stock, underpayment...). Message is safe to show the user. */
public class BusinessException extends Exception {
    public BusinessException(String message) {
        super(message);
    }
}
