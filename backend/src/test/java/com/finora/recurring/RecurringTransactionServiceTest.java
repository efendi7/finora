package com.finora.recurring;

import com.finora.account.Account;
import com.finora.account.AccountRepository;
import com.finora.category.Category;
import com.finora.category.CategoryRepository;
import com.finora.common.exception.BadRequestException;
import com.finora.transaction.TransactionService;
import com.finora.transaction.TransactionType;
import com.finora.transaction.dto.TransactionRequest;
import com.finora.recurring.dto.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecurringTransactionServiceTest {

    @Mock private RecurringTransactionRepository recurringTransactionRepository;
    @Mock private AccountRepository accountRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private TransactionService transactionService;
    @Mock private RecurringMapper recurringMapper;

    @InjectMocks private RecurringTransactionService recurringService;

    @Test
    void should_calculateInitialNextRunDate_monthly_correctly() {
        LocalDate reference = LocalDate.of(2026, 8, 31);
        
        LocalDate next15 = recurringService.calculateNextMonthlyRunDate(reference, 15);
        assertThat(next15).isEqualTo(LocalDate.of(2026, 9, 15));

        LocalDate next31 = recurringService.calculateNextMonthlyRunDate(reference.plusDays(1), 31);
        assertThat(next31).isEqualTo(LocalDate.of(2026, 9, 30));

        LocalDate febRef = LocalDate.of(2026, 2, 1);
        LocalDate next31Feb = recurringService.calculateNextMonthlyRunDate(febRef, 31);
        assertThat(next31Feb).isEqualTo(LocalDate.of(2026, 2, 28));
    }

    @Test
    void should_createRecurringMonthly_when_requestValid() {
        UUID userId = UUID.randomUUID();
        UUID accId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        Account account = Account.builder().id(accId).userId(userId).build();
        Category category = Category.builder().id(catId).userId(userId).isDefault(false).build();
        
        RecurringRequest request = new RecurringRequest(
                accId, catId, TransactionType.EXPENSE, BigDecimal.valueOf(150000), 
                "Sewa", Frequency.MONTHLY, 5, null
        );

        when(accountRepository.findByIdAndUserId(accId, userId)).thenReturn(Optional.of(account));
        when(categoryRepository.findById(catId)).thenReturn(Optional.of(category));
        when(recurringTransactionRepository.save(any(RecurringTransaction.class))).thenAnswer(i -> i.getArgument(0));

        recurringService.createRecurring(userId, request);

        verify(recurringTransactionRepository).save(any(RecurringTransaction.class));
    }

    @Test
    void should_throwBadRequestException_when_monthlyWithoutDayOfMonth() {
        UUID userId = UUID.randomUUID();
        UUID accId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        Account account = Account.builder().id(accId).userId(userId).build();
        Category category = Category.builder().id(catId).userId(userId).isDefault(false).build();
        
        RecurringRequest request = new RecurringRequest(
                accId, catId, TransactionType.EXPENSE, BigDecimal.valueOf(150000), 
                "Sewa", Frequency.MONTHLY, null, null
        );

        when(accountRepository.findByIdAndUserId(accId, userId)).thenReturn(Optional.of(account));
        when(categoryRepository.findById(catId)).thenReturn(Optional.of(category));

        assertThatThrownBy(() -> recurringService.createRecurring(userId, request))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("dayOfMonth wajib diisi antara 1-31 untuk frequency MONTHLY");

        verify(recurringTransactionRepository, never()).save(any(RecurringTransaction.class));
    }

    @Test
    void should_generateTransaction_when_due() {
        UUID userId = UUID.randomUUID();
        UUID accId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        UUID recId = UUID.randomUUID();
        
        RecurringTransaction recurring = RecurringTransaction.builder()
                .id(recId)
                .userId(userId)
                .accountId(accId)
                .categoryId(catId)
                .type(TransactionType.EXPENSE)
                .amount(BigDecimal.valueOf(1000))
                .frequency(Frequency.MONTHLY)
                .dayOfMonth(15)
                .nextRunDate(LocalDate.of(2026, 8, 15))
                .isActive(true)
                .build();

        when(recurringTransactionRepository.findAllByIsActiveTrueAndNextRunDateLessThanEqual(any(LocalDate.class)))
                .thenReturn(List.of(recurring));

        recurringService.processRecurringTransactions(LocalDate.of(2026, 8, 15));

        verify(transactionService).createTransaction(eq(userId), any(TransactionRequest.class));
        
        assertThat(recurring.getNextRunDate()).isEqualTo(LocalDate.of(2026, 9, 15));
        verify(recurringTransactionRepository).save(recurring);
    }

    @Test
    void should_disableRecurring_when_endDatePassed() {
        UUID userId = UUID.randomUUID();
        UUID accId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        UUID recId = UUID.randomUUID();
        
        RecurringTransaction recurring = RecurringTransaction.builder()
                .id(recId)
                .userId(userId)
                .accountId(accId)
                .categoryId(catId)
                .type(TransactionType.EXPENSE)
                .amount(BigDecimal.valueOf(1000))
                .frequency(Frequency.MONTHLY)
                .dayOfMonth(15)
                .nextRunDate(LocalDate.of(2026, 8, 15))
                .endDate(LocalDate.of(2026, 8, 10))
                .isActive(true)
                .build();

        when(recurringTransactionRepository.findAllByIsActiveTrueAndNextRunDateLessThanEqual(any(LocalDate.class)))
                .thenReturn(List.of(recurring));

        recurringService.processRecurringTransactions(LocalDate.of(2026, 8, 15));

        verify(transactionService, never()).createTransaction(any(), any());
        
        assertThat(recurring.isActive()).isFalse();
        verify(recurringTransactionRepository).save(recurring);
    }

    @Test
    void should_notProcess_when_inactive() {
        when(recurringTransactionRepository.findAllByIsActiveTrueAndNextRunDateLessThanEqual(any(LocalDate.class)))
                .thenReturn(Collections.emptyList());

        recurringService.processRecurringTransactions(LocalDate.of(2026, 8, 15));

        verify(transactionService, never()).createTransaction(any(), any());
    }
}
