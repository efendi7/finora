package com.finora.transaction;

import com.finora.account.Account;
import com.finora.account.AccountRepository;
import com.finora.category.Category;
import com.finora.category.CategoryRepository;
import com.finora.common.exception.BusinessRuleException;
import com.finora.common.exception.InsufficientBalanceException;
import com.finora.common.exception.ResourceNotFoundException;
import com.finora.gamification.UserStreak;
import com.finora.gamification.UserStreakRepository;
import com.finora.transaction.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    private final UserStreakRepository userStreakRepository;
    private final TransactionMapper transactionMapper;

    @Transactional
    public TransactionResponse createTransaction(UUID userId, TransactionRequest request) {
        // 1. Validasi kepemilikan akun asal
        Account account = validateAccountOwnership(request.accountId(), userId);

        if (request.type() == TransactionType.TRANSFER) {
            // Validasi transfer
            if (request.targetAccountId() == null) {
                throw new BusinessRuleException("Target account ID wajib diisi untuk transfer");
            }
            if (request.accountId().equals(request.targetAccountId())) {
                throw new BusinessRuleException("Account asal dan tujuan tidak boleh sama");
            }
            if (request.categoryId() != null) {
                throw new BusinessRuleException("Kategori harus kosong untuk transfer");
            }

            // Validasi kepemilikan akun tujuan
            Account targetAccount = validateAccountOwnership(request.targetAccountId(), userId);

            // Validasi saldo account asal
            if (account.getBalance().compareTo(request.amount()) < 0) {
                throw new InsufficientBalanceException("Saldo tidak cukup");
            }

            // Kurangi saldo asal & tambah saldo tujuan
            account.setBalance(account.getBalance().subtract(request.amount()));
            targetAccount.setBalance(targetAccount.getBalance().add(request.amount()));

            accountRepository.save(account);
            accountRepository.save(targetAccount);

            // Simpan transaksi EXPENSE di akun asal
            Transaction sourceTx = Transaction.builder()
                    .accountId(account.getId())
                    .type(TransactionType.TRANSFER)
                    .amount(request.amount())
                    .description(request.description())
                    .transactionDate(request.transactionDate())
                    .build();
            sourceTx = transactionRepository.save(sourceTx);

            // Simpan transaksi INCOME di akun tujuan
            Transaction targetTx = Transaction.builder()
                    .accountId(targetAccount.getId())
                    .type(TransactionType.TRANSFER)
                    .amount(request.amount())
                    .description(request.description())
                    .transactionDate(request.transactionDate())
                    .transferPairId(sourceTx.getId())
                    .build();
            targetTx = transactionRepository.save(targetTx);

            // Hubungkan kembali transaksi asal ke transaksi tujuan
            sourceTx.setTransferPairId(targetTx.getId());
            transactionRepository.save(sourceTx);

            // Update streak gamifikasi
            updateStreak(userId);

            return transactionMapper.toResponse(sourceTx);

        } else {
            // Validasi income/expense
            if (request.targetAccountId() != null) {
                throw new BusinessRuleException("Target account ID hanya diisi untuk transfer");
            }
            if (request.categoryId() == null) {
                throw new BusinessRuleException("Kategori wajib diisi");
            }

            // Validasi kepemilikan kategori
            validateCategoryOwnership(request.categoryId(), userId);

            if (request.type() == TransactionType.EXPENSE) {
                // Validasi saldo
                if (account.getBalance().compareTo(request.amount()) < 0) {
                    throw new InsufficientBalanceException("Saldo tidak cukup");
                }
                account.setBalance(account.getBalance().subtract(request.amount()));
            } else { // INCOME
                account.setBalance(account.getBalance().add(request.amount()));
            }

            accountRepository.save(account);

            Transaction tx = Transaction.builder()
                    .accountId(account.getId())
                    .categoryId(request.categoryId())
                    .type(request.type())
                    .amount(request.amount())
                    .description(request.description())
                    .transactionDate(request.transactionDate())
                    .build();

            tx = transactionRepository.save(tx);

            // Update streak gamifikasi
            updateStreak(userId);

            return transactionMapper.toResponse(tx);
        }
    }

    public Page<TransactionResponse> getAllTransactions(
            UUID userId,
            UUID accountId,
            UUID categoryId,
            TransactionType type,
            LocalDateTime startDate,
            LocalDateTime endDate,
            Pageable pageable) {

        // Dapatkan semua akun milik user untuk validasi IDOR
        List<Account> accounts = accountRepository.findAllByUserId(userId);
        List<UUID> accountIds = accounts.stream().map(Account::getId).toList();

        if (accountIds.isEmpty()) {
            return Page.empty(pageable);
        }

        // Jika user filter by accountId, pastikan itu miliknya
        if (accountId != null && !accountIds.contains(accountId)) {
            throw new ResourceNotFoundException("Account tidak ditemukan");
        }

        // Jika user filter by categoryId, pastikan kategori valid & milik user/default
        if (categoryId != null) {
            validateCategoryOwnership(categoryId, userId);
        }

        return transactionRepository.findAllFiltered(accountIds, accountId, categoryId, type, startDate, endDate, pageable)
                .map(transactionMapper::toResponse);
    }

    public TransactionResponse getTransactionById(UUID userId, UUID id) {
        List<UUID> accountIds = getOwnedAccountIds(userId);
        Transaction tx = transactionRepository.findByIdAndAccountIdIn(id, accountIds)
                .orElseThrow(() -> new ResourceNotFoundException("Transaksi tidak ditemukan"));
        return transactionMapper.toResponse(tx);
    }

    @Transactional
    public TransactionResponse updateTransaction(UUID userId, UUID id, TransactionRequest request) {
        List<UUID> accountIds = getOwnedAccountIds(userId);
        Transaction tx = transactionRepository.findByIdAndAccountIdIn(id, accountIds)
                .orElseThrow(() -> new ResourceNotFoundException("Transaksi tidak ditemukan"));

        // Proteksi: Update TRANSFER tidak diizinkan di Fase 1
        if (tx.getType() == TransactionType.TRANSFER || request.type() == TransactionType.TRANSFER) {
            throw new BusinessRuleException("Transaksi bertipe TRANSFER tidak dapat diubah");
        }

        if (request.categoryId() == null) {
            throw new BusinessRuleException("Kategori wajib diisi");
        }
        validateCategoryOwnership(request.categoryId(), userId);

        Account oldAccount = accountRepository.findById(tx.getAccountId())
                .orElseThrow(() -> new ResourceNotFoundException("Account lama tidak ditemukan"));

        // Reverse old balance effect
        if (tx.getType() == TransactionType.INCOME) {
            oldAccount.setBalance(oldAccount.getBalance().subtract(tx.getAmount()));
        } else { // EXPENSE
            oldAccount.setBalance(oldAccount.getBalance().add(tx.getAmount()));
        }

        Account newAccount = oldAccount;
        if (!tx.getAccountId().equals(request.accountId())) {
            newAccount = validateAccountOwnership(request.accountId(), userId);
        }

        // Apply new balance effect
        if (request.type() == TransactionType.INCOME) {
            newAccount.setBalance(newAccount.getBalance().add(request.amount()));
        } else { // EXPENSE
            if (newAccount.getBalance().compareTo(request.amount()) < 0) {
                // Rollback state by throwing exception
                throw new InsufficientBalanceException("Saldo tidak cukup");
            }
            newAccount.setBalance(newAccount.getBalance().subtract(request.amount()));
        }

        // Save accounts
        accountRepository.save(oldAccount);
        if (!oldAccount.getId().equals(newAccount.getId())) {
            accountRepository.save(newAccount);
        }

        // Update transaction
        tx.setAccountId(newAccount.getId());
        tx.setCategoryId(request.categoryId());
        tx.setType(request.type());
        tx.setAmount(request.amount());
        tx.setDescription(request.description());
        tx.setTransactionDate(request.transactionDate());

        Transaction saved = transactionRepository.save(tx);
        return transactionMapper.toResponse(saved);
    }

    @Transactional
    public void deleteTransaction(UUID userId, UUID id) {
        List<UUID> accountIds = getOwnedAccountIds(userId);
        Transaction tx = transactionRepository.findByIdAndAccountIdIn(id, accountIds)
                .orElseThrow(() -> new ResourceNotFoundException("Transaksi tidak ditemukan"));

        if (tx.getType() == TransactionType.TRANSFER) {
            // Delete transfer pair
            if (tx.getTransferPairId() != null) {
                Transaction pairTx = transactionRepository.findById(tx.getTransferPairId()).orElse(null);
                if (pairTx != null) {
                    Account sourceAcc = accountRepository.findById(tx.getAccountId()).orElse(null);
                    Account targetAcc = accountRepository.findById(pairTx.getAccountId()).orElse(null);

                    // Revert balance (EXPENSE side gets added, INCOME side gets subtracted)
                    if (sourceAcc != null && targetAcc != null) {
                        if (tx.getAmount() != null) {
                            sourceAcc.setBalance(sourceAcc.getBalance().add(tx.getAmount()));
                            targetAcc.setBalance(targetAcc.getBalance().subtract(tx.getAmount()));
                            accountRepository.save(sourceAcc);
                            accountRepository.save(targetAcc);
                        }
                    }
                    transactionRepository.delete(pairTx);
                }
            }
            transactionRepository.delete(tx);
        } else {
            // Delete standard income/expense
            Account account = accountRepository.findById(tx.getAccountId())
                    .orElseThrow(() -> new ResourceNotFoundException("Account tidak ditemukan"));

            // Revert balance
            if (tx.getType() == TransactionType.INCOME) {
                account.setBalance(account.getBalance().subtract(tx.getAmount()));
            } else { // EXPENSE
                account.setBalance(account.getBalance().add(tx.getAmount()));
            }

            accountRepository.save(account);
            transactionRepository.delete(tx);
        }
    }

    // -------------------------------------------------------------------------

    private Account validateAccountOwnership(UUID accountId, UUID userId) {
        return accountRepository.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Account tidak ditemukan"));
    }

    private void validateCategoryOwnership(UUID categoryId, UUID userId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Kategori tidak ditemukan"));
        if (!category.isDefault() && !userId.equals(category.getUserId())) {
            throw new ResourceNotFoundException("Kategori tidak ditemukan");
        }
    }

    private List<UUID> getOwnedAccountIds(UUID userId) {
        return accountRepository.findAllByUserId(userId).stream()
                .map(Account::getId)
                .toList();
    }

    private void updateStreak(UUID userId) {
        UserStreak streak = userStreakRepository.findByUserId(userId)
                .orElseGet(() -> UserStreak.builder()
                        .userId(userId)
                        .currentStreak(0)
                        .longestStreak(0)
                        .build());

        LocalDate today = LocalDate.now();
        LocalDate lastLogged = streak.getLastLoggedDate();

        if (lastLogged == null) {
            streak.setCurrentStreak(1);
            streak.setLongestStreak(Math.max(streak.getLongestStreak(), 1));
        } else if (lastLogged.equals(today.minusDays(1))) {
            streak.setCurrentStreak(streak.getCurrentStreak() + 1);
            streak.setLongestStreak(Math.max(streak.getLongestStreak(), streak.getCurrentStreak()));
        } else if (lastLogged.isBefore(today.minusDays(1))) {
            streak.setCurrentStreak(1);
            streak.setLongestStreak(Math.max(streak.getLongestStreak(), 1));
        } // Jika log hari ini, biarkan streak tetap

        streak.setLastLoggedDate(today);
        userStreakRepository.save(streak);
    }
}
