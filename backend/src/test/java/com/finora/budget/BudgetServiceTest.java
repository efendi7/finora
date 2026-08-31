package com.finora.budget;

import com.finora.account.Account;
import com.finora.account.AccountRepository;
import com.finora.category.Category;
import com.finora.category.CategoryRepository;
import com.finora.category.CategoryType;
import com.finora.common.exception.BadRequestException;
import com.finora.common.exception.DuplicateBudgetException;
import com.finora.common.exception.ResourceNotFoundException;
import com.finora.transaction.TransactionRepository;
import com.finora.budget.dto.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BudgetServiceTest {

    @Mock private BudgetRepository budgetRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private AccountRepository accountRepository;
    @Mock private TransactionRepository transactionRepository;
    @Mock private BudgetMapper budgetMapper;

    @InjectMocks private BudgetService budgetService;

    @Test
    void should_createBudget_when_categoryExpenseAndNoDuplicate() {
        UUID userId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        Category category = Category.builder().id(catId).userId(userId).type(CategoryType.EXPENSE).isDefault(false).build();
        BudgetRequest request = new BudgetRequest(catId, BigDecimal.valueOf(1000));

        when(categoryRepository.findById(catId)).thenReturn(Optional.of(category));
        when(budgetRepository.findByUserIdAndCategoryIdAndPeriodStart(eq(userId), eq(catId), any(LocalDate.class)))
                .thenReturn(Optional.empty());
        when(budgetRepository.save(any(Budget.class))).thenAnswer(i -> i.getArgument(0));

        budgetService.createBudget(userId, request);

        verify(budgetRepository).save(any(Budget.class));
    }

    @Test
    void should_throwBadRequestException_when_categoryIncome() {
        UUID userId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        Category category = Category.builder().id(catId).userId(userId).type(CategoryType.INCOME).isDefault(false).build();
        BudgetRequest request = new BudgetRequest(catId, BigDecimal.valueOf(1000));

        when(categoryRepository.findById(catId)).thenReturn(Optional.of(category));

        assertThatThrownBy(() -> budgetService.createBudget(userId, request))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Budget hanya bisa dibuat untuk kategori bertipe EXPENSE");

        verify(budgetRepository, never()).save(any(Budget.class));
    }

    @Test
    void should_throwDuplicateBudgetException_when_duplicateExists() {
        UUID userId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        Category category = Category.builder().id(catId).userId(userId).type(CategoryType.EXPENSE).isDefault(false).build();
        BudgetRequest request = new BudgetRequest(catId, BigDecimal.valueOf(1000));

        when(categoryRepository.findById(catId)).thenReturn(Optional.of(category));
        when(budgetRepository.findByUserIdAndCategoryIdAndPeriodStart(eq(userId), eq(catId), any(LocalDate.class)))
                .thenReturn(Optional.of(new Budget()));

        assertThatThrownBy(() -> budgetService.createBudget(userId, request))
                .isInstanceOf(DuplicateBudgetException.class)
                .hasMessage("Budget untuk kategori ini di periode berjalan sudah ada");

        verify(budgetRepository, never()).save(any(Budget.class));
    }

    @Test
    void should_getBudgetById_withRealisasi() {
        UUID userId = UUID.randomUUID();
        UUID budgetId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        UUID accId = UUID.randomUUID();
        Category category = Category.builder().id(catId).name("Makan").type(CategoryType.EXPENSE).build();
        Budget budget = Budget.builder()
                .id(budgetId)
                .userId(userId)
                .categoryId(catId)
                .amountLimit(BigDecimal.valueOf(1000))
                .periodStart(LocalDate.now().withDayOfMonth(1))
                .periodEnd(LocalDate.now().withDayOfMonth(28))
                .build();

        when(budgetRepository.findByIdAndUserId(budgetId, userId)).thenReturn(Optional.of(budget));
        when(categoryRepository.findById(catId)).thenReturn(Optional.of(category));
        when(accountRepository.findAllByUserId(userId)).thenReturn(List.of(Account.builder().id(accId).build()));
        when(transactionRepository.sumExpensesByCategoryAndDateRange(eq(List.of(accId)), eq(catId), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(BigDecimal.valueOf(850));

        BudgetSummaryResponse summary = budgetService.getBudgetById(userId, budgetId);

        assertThat(summary.spent()).isEqualByComparingTo(BigDecimal.valueOf(850));
        assertThat(summary.remaining()).isEqualByComparingTo(BigDecimal.valueOf(150));
        assertThat(summary.percentageUsed()).isEqualTo(85.0);
        assertThat(summary.status()).isEqualTo("warning");
    }

    @Test
    void should_returnExceeded_when_spentExceedsLimit() {
        UUID userId = UUID.randomUUID();
        UUID budgetId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        UUID accId = UUID.randomUUID();
        Category category = Category.builder().id(catId).name("Makan").type(CategoryType.EXPENSE).build();
        Budget budget = Budget.builder()
                .id(budgetId)
                .userId(userId)
                .categoryId(catId)
                .amountLimit(BigDecimal.valueOf(1000))
                .periodStart(LocalDate.now().withDayOfMonth(1))
                .periodEnd(LocalDate.now().withDayOfMonth(28))
                .build();

        when(budgetRepository.findByIdAndUserId(budgetId, userId)).thenReturn(Optional.of(budget));
        when(categoryRepository.findById(catId)).thenReturn(Optional.of(category));
        when(accountRepository.findAllByUserId(userId)).thenReturn(List.of(Account.builder().id(accId).build()));
        when(transactionRepository.sumExpensesByCategoryAndDateRange(eq(List.of(accId)), eq(catId), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(BigDecimal.valueOf(1200));

        BudgetSummaryResponse summary = budgetService.getBudgetById(userId, budgetId);

        assertThat(summary.spent()).isEqualByComparingTo(BigDecimal.valueOf(1200));
        assertThat(summary.remaining()).isEqualByComparingTo(BigDecimal.valueOf(-200));
        assertThat(summary.percentageUsed()).isEqualTo(120.0);
        assertThat(summary.status()).isEqualTo("exceeded");
    }

    @Test
    void should_throwResourceNotFoundException_when_accessOtherUserBudget() {
        UUID userId = UUID.randomUUID();
        UUID budgetId = UUID.randomUUID();

        when(budgetRepository.findByIdAndUserId(budgetId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> budgetService.getBudgetById(userId, budgetId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Budget tidak ditemukan");
    }
}
