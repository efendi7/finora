package com.finora.common.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Dilempar saat terjadi pelanggaran business rule.
 * Contoh: email duplikat saat register.
 * GlobalExceptionHandler memetakan ini ke HTTP 409.
 */
@ResponseStatus(HttpStatus.CONFLICT)
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
