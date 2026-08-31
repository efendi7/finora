package com.finora.account;

import com.finora.account.dto.*;
import com.finora.common.exception.BusinessRuleException;
import com.finora.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final AccountMapper accountMapper;

    @Transactional
    public AccountResponse createAccount(UUID userId, AccountRequest request) {
        Account account = Account.builder()
                .userId(userId)
                .name(request.name())
                .accountType(request.accountType())
                .balance(request.initialBalance())
                .currency("IDR")
                .build();

        Account saved = accountRepository.save(account);
        return accountMapper.toResponse(saved);
    }

    public List<AccountResponse> getAllAccounts(UUID userId) {
        return accountRepository.findAllByUserId(userId).stream()
                .map(accountMapper::toResponse)
                .toList();
    }

    public AccountResponse getAccountById(UUID userId, UUID accountId) {
        Account account = findOwnedAccountOrThrow(userId, accountId);
        return accountMapper.toResponse(account);
    }

    @Transactional
    public AccountResponse updateAccount(UUID userId, UUID accountId, AccountRequest request) {
        Account account = findOwnedAccountOrThrow(userId, accountId);
        account.setName(request.name());
        account.setAccountType(request.accountType());
        // Balance is NOT updated via this endpoint as per business rules
        Account saved = accountRepository.save(account);
        return accountMapper.toResponse(saved);
    }

    @Transactional
    public void deleteAccount(UUID userId, UUID accountId) {
        Account account = findOwnedAccountOrThrow(userId, accountId);

        long transactionCount = accountRepository.countTransactionsByAccountId(accountId);
        if (transactionCount > 0) {
            throw new BusinessRuleException("Account tidak bisa dihapus karena memiliki transaksi terkait. Silakan bersihkan transaksi terlebih dahulu.");
        }

        accountRepository.delete(account);
    }

    private Account findOwnedAccountOrThrow(UUID userId, UUID accountId) {
        return accountRepository.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Account tidak ditemukan"));
    }
}
