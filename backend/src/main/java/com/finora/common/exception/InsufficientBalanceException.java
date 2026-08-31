package com.finora.common.exception;

/**
 * Exception yang dilempar saat saldo akun tidak mencukupi untuk transaksi EXPENSE atau TRANSFER.
 * Mengembalikan HTTP 422 Unprocessable Entity.
 */
public class InsufficientBalanceException extends RuntimeException {
    public InsufficientBalanceException(String message) {
        super(message);
    }
}
