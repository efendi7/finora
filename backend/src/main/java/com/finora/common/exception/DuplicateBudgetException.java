package com.finora.common.exception;

/**
 * Exception yang dilempar saat budget untuk kategori dan periode tersebut sudah ada.
 * Mewarisi BusinessRuleException sehingga otomatis menghasilkan HTTP 409 Conflict.
 */
public class DuplicateBudgetException extends BusinessRuleException {
    public DuplicateBudgetException(String message) {
        super(message);
    }
}
