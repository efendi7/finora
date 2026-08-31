package com.finora;

import org.junit.jupiter.api.Test;

/**
 * Placeholder test class.
 * Spring context test akan ditambahkan ketika minimal config sudah siap
 * (datasource, security, dll). Saat ini hanya marker agar Maven tidak gagal
 * karena tidak ada test sama sekali.
 */
class FinoraApplicationTests {

    @Test
    void contextLoads() {
        // Context test diaktifkan setelah datasource tersedia.
        // Untuk local dev: pastikan PostgreSQL jalan dan profile dev aktif.
    }
}
