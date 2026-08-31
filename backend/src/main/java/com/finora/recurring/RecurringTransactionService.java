package com.finora.recurring;

import com.finora.account.Account;
import com.finora.account.AccountRepository;
import com.finora.category.Category;
import com.finora.category.CategoryRepository;
import com.finora.common.exception.BadRequestException;
import com.finora.common.exception.ResourceNotFoundException;
import com.finora.transaction.TransactionService;
import com.finora.transaction.TransactionType;
import com.finora.transaction.dto.TransactionRequest;
import com.finora.recurring.dto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecurringTransactionService {

    private final RecurringTransactionRepository recurringTransactionRepository;
    private final AccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    private final TransactionService transactionService;
    private final RecurringMapper recurringMapper;

    @Transactional
    public RecurringResponse createRecurring(UUID userId, RecurringRequest request) {
        validateRequestRules(userId, request);

        LocalDate today = LocalDate.now();
        LocalDate nextRunDate = calculateInitialNextRunDate(today, request.frequency(), request.dayOfMonth());

        RecurringTransaction recurring = RecurringTransaction.builder()
                .userId(userId)
                .accountId(request.accountId())
                .categoryId(request.categoryId())
                .type(request.type())
                .amount(request.amount())
                .description(request.description())
                .frequency(request.frequency())
                .dayOfMonth(request.dayOfMonth())
                .nextRunDate(nextRunDate)
                .endDate(request.endDate())
                .isActive(true)
                .build();

        RecurringTransaction saved = recurringTransactionRepository.save(recurring);
        return recurringMapper.toResponse(saved);
    }

    public List<RecurringResponse> getAllRecurring(UUID userId) {
        return recurringTransactionRepository.findAllByUserId(userId).stream()
                .map(recurringMapper::toResponse)
                .toList();
    }

    public RecurringResponse getRecurringById(UUID userId, UUID id) {
        RecurringTransaction recurring = recurringTransactionRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Recurring transaction tidak ditemukan"));
        return recurringMapper.toResponse(recurring);
    }

    @Transactional
    public RecurringResponse updateRecurring(UUID userId, UUID id, RecurringRequest request) {
        RecurringTransaction recurring = recurringTransactionRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Recurring transaction tidak ditemukan"));

        validateRequestRules(userId, request);

        // Jika frekuensi atau dayOfMonth berubah, hitung ulang nextRunDate
        if (recurring.getFrequency() != request.frequency() || 
            (request.frequency() == Frequency.MONTHLY && !request.dayOfMonth().equals(recurring.getDayOfMonth()))) {
            LocalDate today = LocalDate.now();
            LocalDate nextRunDate = calculateInitialNextRunDate(today, request.frequency(), request.dayOfMonth());
            recurring.setNextRunDate(nextRunDate);
        }

        recurring.setAccountId(request.accountId());
        recurring.setCategoryId(request.categoryId());
        recurring.setType(request.type());
        recurring.setAmount(request.amount());
        recurring.setDescription(request.description());
        recurring.setFrequency(request.frequency());
        recurring.setDayOfMonth(request.dayOfMonth());
        recurring.setEndDate(request.endDate());

        RecurringTransaction updated = recurringTransactionRepository.save(recurring);
        return recurringMapper.toResponse(updated);
    }

    @Transactional
    public void deleteRecurring(UUID userId, UUID id) {
        RecurringTransaction recurring = recurringTransactionRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Recurring transaction tidak ditemukan"));
        recurringTransactionRepository.delete(recurring);
    }

    @Transactional
    public RecurringResponse toggleRecurring(UUID userId, UUID id) {
        RecurringTransaction recurring = recurringTransactionRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Recurring transaction tidak ditemukan"));

        recurring.setActive(!recurring.isActive());
        RecurringTransaction updated = recurringTransactionRepository.save(recurring);
        return recurringMapper.toResponse(updated);
    }

    /**
     * Memproses seluruh recurring transaction yang jatuh tempo.
     * Dipanggil oleh scheduler dan diekspos untuk unit testing.
     */
    @Transactional
    public void processRecurringTransactions(LocalDate date) {
        List<RecurringTransaction> dueRecurrings = recurringTransactionRepository.findAllByIsActiveTrueAndNextRunDateLessThanEqual(date);
        log.info("Memproses {} recurring transaction yang jatuh tempo pada tanggal {}", dueRecurrings.size(), date);

        for (RecurringTransaction recurring : dueRecurrings) {
            // Jika tanggal nextRunDate melebihi endDate, nonaktifkan
            if (recurring.getEndDate() != null && recurring.getNextRunDate().isAfter(recurring.getEndDate())) {
                recurring.setActive(false);
                recurringTransactionRepository.save(recurring);
                continue;
            }

            try {
                // Generate Transaksi baru
                TransactionRequest txRequest = new TransactionRequest(
                        recurring.getAccountId(),
                        recurring.getCategoryId(),
                        null,
                        recurring.getType(),
                        recurring.getAmount(),
                        recurring.getNextRunDate().atTime(9, 0), // Default jam 09:00
                        recurring.getDescription()
                );
                transactionService.createTransaction(recurring.getUserId(), txRequest);

                // Hitung next run date berikutnya
                LocalDate nextDate = calculateNextRunDate(recurring.getNextRunDate(), recurring.getFrequency(), recurring.getDayOfMonth());
                recurring.setNextRunDate(nextDate);

                // Jika setelah di-update, nextDate sudah melewati endDate, nonaktifkan untuk run berikutnya
                if (recurring.getEndDate() != null && nextDate.isAfter(recurring.getEndDate())) {
                    recurring.setActive(false);
                }

                recurringTransactionRepository.save(recurring);
                log.info("Sukses memproses transaksi otomatis untuk recurring ID: {}", recurring.getId());

            } catch (Exception e) {
                log.error("Gagal men-generate transaksi otomatis untuk recurring ID: {}", recurring.getId(), e);
            }
        }
    }

    // -------------------------------------------------------------------------

    private void validateRequestRules(UUID userId, RecurringRequest request) {
        // Validasi tipe (tidak ada TRANSFER berulang)
        if (request.type() == TransactionType.TRANSFER) {
            throw new BadRequestException("Recurring dengan tipe TRANSFER tidak didukung");
        }

        // Validasi kepemilikan account
        Account account = accountRepository.findByIdAndUserId(request.accountId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Account tidak ditemukan"));

        // Validasi kepemilikan category
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Kategori tidak ditemukan"));
        if (!category.isDefault() && !userId.equals(category.getUserId())) {
            throw new ResourceNotFoundException("Kategori tidak ditemukan");
        }

        // Validasi aturan frequency
        if (request.frequency() == Frequency.MONTHLY) {
            if (request.dayOfMonth() == null || request.dayOfMonth() < 1 || request.dayOfMonth() > 31) {
                throw new BadRequestException("dayOfMonth wajib diisi antara 1-31 untuk frequency MONTHLY");
            }
        } else {
            if (request.dayOfMonth() != null) {
                throw new BadRequestException("dayOfMonth harus kosong untuk frequency DAILY atau WEEKLY");
            }
        }

        // Validasi endDate
        if (request.endDate() != null && !request.endDate().isAfter(LocalDate.now())) {
            throw new BadRequestException("endDate harus setelah hari ini");
        }
    }

    public LocalDate calculateInitialNextRunDate(LocalDate today, Frequency frequency, Integer dayOfMonth) {
        if (frequency == Frequency.MONTHLY) {
            return calculateNextMonthlyRunDate(today, dayOfMonth);
        }
        // DAILY dan WEEKLY mulai hari ini
        return today;
    }

    public LocalDate calculateNextRunDate(LocalDate currentRunDate, Frequency frequency, Integer dayOfMonth) {
        return switch (frequency) {
            case DAILY -> currentRunDate.plusDays(1);
            case WEEKLY -> currentRunDate.plusWeeks(1);
            case MONTHLY -> calculateNextMonthlyRunDate(currentRunDate.plusDays(1), dayOfMonth);
        };
    }

    public LocalDate calculateNextMonthlyRunDate(LocalDate referenceDate, int dayOfMonth) {
        LocalDate candidate = getValidDayOfMonth(referenceDate, dayOfMonth);
        if (candidate.isBefore(referenceDate)) {
            // Pindahkan ke bulan berikutnya
            candidate = getValidDayOfMonth(referenceDate.plusMonths(1), dayOfMonth);
        }
        return candidate;
    }

    private LocalDate getValidDayOfMonth(LocalDate date, int day) {
        int maxDays = date.lengthOfMonth();
        int targetDay = Math.min(day, maxDays);
        return date.withDayOfMonth(targetDay);
    }
}
