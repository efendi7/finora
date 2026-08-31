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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final CategoryRepository categoryRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final BudgetMapper budgetMapper;

    @Transactional
    public BudgetResponse createBudget(UUID userId, BudgetRequest request) {
        // Tentukan periode (bulan berjalan)
        LocalDate today = LocalDate.now();
        LocalDate periodStart = today.withDayOfMonth(1);
        LocalDate periodEnd = today.with(TemporalAdjusters.lastDayOfMonth());

        // Validasi Kategori
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Kategori tidak ditemukan"));

        // Validasi kepemilikan kategori
        if (!category.isDefault() && !userId.equals(category.getUserId())) {
            throw new ResourceNotFoundException("Kategori tidak ditemukan");
        }

        // Budget hanya boleh untuk EXPENSE
        if (category.getType() != CategoryType.EXPENSE) {
            throw new BadRequestException("Budget hanya bisa dibuat untuk kategori bertipe EXPENSE");
        }

        // Cek duplikat budget untuk kategori & periode yang sama
        Optional<Budget> existing = budgetRepository.findByUserIdAndCategoryIdAndPeriodStart(userId, request.categoryId(), periodStart);
        if (existing.isPresent()) {
            throw new DuplicateBudgetException("Budget untuk kategori ini di periode berjalan sudah ada");
        }

        Budget budget = Budget.builder()
                .userId(userId)
                .categoryId(request.categoryId())
                .amountLimit(request.amountLimit())
                .period("MONTHLY")
                .periodStart(periodStart)
                .periodEnd(periodEnd)
                .build();

        Budget saved = budgetRepository.save(budget);
        return budgetMapper.toResponse(saved);
    }

    public List<BudgetResponse> getAllBudgets(UUID userId, String periodStr) {
        LocalDate periodStart;
        if (periodStr != null && !periodStr.trim().isEmpty()) {
            try {
                // Parse yyyy-MM
                periodStart = LocalDate.parse(periodStr + "-01");
            } catch (Exception e) {
                throw new BadRequestException("Format periode tidak valid, gunakan yyyy-MM");
            }
        } else {
            periodStart = LocalDate.now().withDayOfMonth(1);
        }

        return budgetRepository.findAllByUserIdAndPeriodStart(userId, periodStart).stream()
                .map(budgetMapper::toResponse)
                .toList();
    }

    public BudgetSummaryResponse getBudgetById(UUID userId, UUID id) {
        Budget budget = budgetRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Budget tidak ditemukan"));

        // Hitung realisasi (spent)
        BigDecimal spent = calculateSpentRealTime(userId, budget.getCategoryId(), budget.getPeriodStart(), budget.getPeriodEnd());
        BigDecimal remaining = budget.getAmountLimit().subtract(spent);

        double percentageUsed = 0.0;
        if (budget.getAmountLimit().compareTo(BigDecimal.ZERO) > 0) {
            percentageUsed = spent.divide(budget.getAmountLimit(), 4, RoundingMode.HALF_UP).doubleValue() * 100;
        }
        percentageUsed = Math.round(percentageUsed * 10.0) / 10.0;

        String status = determineStatus(percentageUsed);

        Category category = categoryRepository.findById(budget.getCategoryId()).orElse(null);
        String categoryName = category != null ? category.getName() : "Unknown";

        return new BudgetSummaryResponse(
                budget.getId(),
                budget.getCategoryId(),
                categoryName,
                budget.getAmountLimit(),
                spent,
                remaining,
                percentageUsed,
                status
        );
    }

    public List<BudgetSummaryResponse> getBudgetSummary(UUID userId) {
        LocalDate periodStart = LocalDate.now().withDayOfMonth(1);
        LocalDate periodEnd = LocalDate.now().with(TemporalAdjusters.lastDayOfMonth());

        List<Budget> budgets = budgetRepository.findAllByUserIdAndPeriodStart(userId, periodStart);

        // Ambil account IDs milik user
        List<UUID> accountIds = accountRepository.findAllByUserId(userId).stream()
                .map(Account::getId)
                .toList();

        // Ambil data realisasi pengeluaran
        Map<UUID, BigDecimal> spentMap = Map.of();
        if (!accountIds.isEmpty()) {
            LocalDateTime startDateTime = periodStart.atStartOfDay();
            LocalDateTime endDateTime = periodEnd.atTime(LocalTime.MAX);
            List<Object[]> queryResults = transactionRepository.sumExpensesGroupByCategoryId(accountIds, startDateTime, endDateTime);
            spentMap = queryResults.stream()
                    .collect(Collectors.toMap(
                            row -> (UUID) row[0],
                            row -> (BigDecimal) row[1],
                            (a, b) -> a
                    ));
        }

        // Ambil nama kategori
        Map<UUID, String> categoryNamesMap = categoryRepository.findAllByUserIdOrIsDefaultTrue(userId).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName, (a, b) -> a));

        final Map<UUID, BigDecimal> finalSpentMap = spentMap;
        return budgets.stream()
                .map(budget -> {
                    BigDecimal spent = finalSpentMap.getOrDefault(budget.getCategoryId(), BigDecimal.ZERO);
                    BigDecimal remaining = budget.getAmountLimit().subtract(spent);

                    double percentageUsed = 0.0;
                    if (budget.getAmountLimit().compareTo(BigDecimal.ZERO) > 0) {
                        percentageUsed = spent.divide(budget.getAmountLimit(), 4, RoundingMode.HALF_UP).doubleValue() * 100;
                    }
                    percentageUsed = Math.round(percentageUsed * 10.0) / 10.0;

                    String status = determineStatus(percentageUsed);
                    String categoryName = categoryNamesMap.getOrDefault(budget.getCategoryId(), "Unknown");

                    return new BudgetSummaryResponse(
                            budget.getId(),
                            budget.getCategoryId(),
                            categoryName,
                            budget.getAmountLimit(),
                            spent,
                            remaining,
                            percentageUsed,
                            status
                    );
                })
                .toList();
    }

    @Transactional
    public BudgetResponse updateBudget(UUID userId, UUID id, BudgetRequest request) {
        Budget budget = budgetRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Budget tidak ditemukan"));

        // Validasi Kategori jika berubah
        if (!budget.getCategoryId().equals(request.categoryId())) {
            Category category = categoryRepository.findById(request.categoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Kategori tidak ditemukan"));

            if (!category.isDefault() && !userId.equals(category.getUserId())) {
                throw new ResourceNotFoundException("Kategori tidak ditemukan");
            }

            if (category.getType() != CategoryType.EXPENSE) {
                throw new BadRequestException("Budget hanya bisa dibuat untuk kategori bertipe EXPENSE");
            }

            // Cek duplikat
            Optional<Budget> existing = budgetRepository.findByUserIdAndCategoryIdAndPeriodStart(userId, request.categoryId(), budget.getPeriodStart());
            if (existing.isPresent()) {
                throw new DuplicateBudgetException("Budget untuk kategori ini di periode berjalan sudah ada");
            }
            budget.setCategoryId(request.categoryId());
        }

        budget.setAmountLimit(request.amountLimit());
        Budget updated = budgetRepository.save(budget);
        return budgetMapper.toResponse(updated);
    }

    @Transactional
    public void deleteBudget(UUID userId, UUID id) {
        Budget budget = budgetRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Budget tidak ditemukan"));
        budgetRepository.delete(budget);
    }

    // -------------------------------------------------------------------------

    private BigDecimal calculateSpentRealTime(UUID userId, UUID categoryId, LocalDate start, LocalDate end) {
        List<UUID> accountIds = accountRepository.findAllByUserId(userId).stream()
                .map(Account::getId)
                .toList();

        if (accountIds.isEmpty()) {
            return BigDecimal.ZERO;
        }

        LocalDateTime startDateTime = start.atStartOfDay();
        LocalDateTime endDateTime = end.atTime(LocalTime.MAX);

        return transactionRepository.sumExpensesByCategoryAndDateRange(accountIds, categoryId, startDateTime, endDateTime);
    }

    private String determineStatus(double percentageUsed) {
        if (percentageUsed >= 100.0) {
            return "exceeded";
        } else if (percentageUsed >= 80.0) {
            return "warning";
        } else {
            return "normal";
        }
    }
}
