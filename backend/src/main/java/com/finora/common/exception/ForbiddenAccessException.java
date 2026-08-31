package com.finora.common.exception;

/**
 * Exception yang dilempar saat user mencoba mengakses/memodifikasi resource
 * yang valid tapi tidak diizinkan (misalnya mengedit kategori default) -> 403 Forbidden.
 */
public class ForbiddenAccessException extends RuntimeException {
    public ForbiddenAccessException(String message) {
        super(message);
    }
}
