package com.finora.common.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Dilempar saat kredensial login tidak valid.
 * Pesan sengaja generik ("Email atau password salah") untuk mencegah user enumeration.
 * GlobalExceptionHandler memetakan ini ke HTTP 401.
 */
@ResponseStatus(HttpStatus.UNAUTHORIZED)
public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException(String message) {
        super(message);
    }
}
