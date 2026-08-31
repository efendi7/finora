package com.finora.common.exception;

/**
 * Exception yang dilempar saat request client tidak valid atau melanggar aturan input bisnis.
 * Mengembalikan HTTP 400 Bad Request.
 */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
