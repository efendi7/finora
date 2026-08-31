package com.finora.recurring;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Slf4j
@Component
@RequiredArgsConstructor
public class RecurringTransactionScheduler {

    private final RecurringTransactionService recurringTransactionService;

    /**
     * Berjalan otomatis setiap hari pukul 01:00 pagi.
     */
    @Scheduled(cron = "0 0 1 * * *")
    public void runDailyRecurringJob() {
        log.info("Memulai scheduled job untuk Recurring Transactions...");
        recurringTransactionService.processRecurringTransactions(LocalDate.now());
        log.info("Selesai menjalankan scheduled job.");
    }
}
