package com.finora.account;

import com.finora.account.dto.*;
import com.finora.common.exception.BusinessRuleException;
import com.finora.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AccountMapper accountMapper;

    @InjectMocks
    private AccountService accountService;

    @Test
    void should_createAccount_when_requestValid() {
        UUID userId = UUID.randomUUID();
        AccountRequest request = new AccountRequest("BCA", AccountType.BANK, BigDecimal.valueOf(500000));
        Account savedAccount = Account.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .name("BCA")
                .accountType(AccountType.BANK)
                .balance(BigDecimal.valueOf(500000))
                .currency("IDR")
                .build();
        AccountResponse expectedResponse = new AccountResponse(
                savedAccount.getId(), "BCA", AccountType.BANK, BigDecimal.valueOf(500000), "IDR", null);

        when(accountRepository.save(any(Account.class))).thenReturn(savedAccount);
        when(accountMapper.toResponse(savedAccount)).thenReturn(expectedResponse);

        AccountResponse result = accountService.createAccount(userId, request);

        assertThat(result.name()).isEqualTo("BCA");
        assertThat(result.balance()).isEqualTo(BigDecimal.valueOf(500000));
        verify(accountRepository).save(any(Account.class));
    }

    @Test
    void should_getAllAccounts_ownedByUser() {
        UUID userId = UUID.randomUUID();
        Account account1 = Account.builder().id(UUID.randomUUID()).userId(userId).name("BCA").build();
        Account account2 = Account.builder().id(UUID.randomUUID()).userId(userId).name("Cash").build();
        AccountResponse response1 = new AccountResponse(account1.getId(), "BCA", AccountType.BANK, BigDecimal.ZERO, "IDR", null);
        AccountResponse response2 = new AccountResponse(account2.getId(), "Cash", AccountType.CASH, BigDecimal.ZERO, "IDR", null);

        when(accountRepository.findAllByUserId(userId)).thenReturn(List.of(account1, account2));
        when(accountMapper.toResponse(account1)).thenReturn(response1);
        when(accountMapper.toResponse(account2)).thenReturn(response2);

        List<AccountResponse> results = accountService.getAllAccounts(userId);

        assertThat(results).hasSize(2);
        assertThat(results.get(0).name()).isEqualTo("BCA");
        assertThat(results.get(1).name()).isEqualTo("Cash");
    }

    @Test
    void should_throwResourceNotFoundException_when_accountNotOwnedByUser() {
        UUID userId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();

        when(accountRepository.findByIdAndUserId(accountId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.getAccountById(userId, accountId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Account tidak ditemukan");
    }

    @Test
    void should_updateAccount_without_changing_balance() {
        UUID userId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        AccountRequest request = new AccountRequest("BCA Baru", AccountType.BANK, BigDecimal.valueOf(999999));
        Account existingAccount = Account.builder()
                .id(accountId)
                .userId(userId)
                .name("BCA")
                .accountType(AccountType.BANK)
                .balance(BigDecimal.valueOf(500000))
                .currency("IDR")
                .build();
        AccountResponse response = new AccountResponse(accountId, "BCA Baru", AccountType.BANK, BigDecimal.valueOf(500000), "IDR", null);

        when(accountRepository.findByIdAndUserId(accountId, userId)).thenReturn(Optional.of(existingAccount));
        when(accountRepository.save(existingAccount)).thenReturn(existingAccount);
        when(accountMapper.toResponse(existingAccount)).thenReturn(response);

        AccountResponse result = accountService.updateAccount(userId, accountId, request);

        assertThat(result.name()).isEqualTo("BCA Baru");
        assertThat(result.balance()).isEqualTo(BigDecimal.valueOf(500000)); // Balance unchanged
        verify(accountRepository).save(existingAccount);
    }

    @Test
    void should_throwBusinessRuleException_when_deleting_account_with_transactions() {
        UUID userId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        Account account = Account.builder().id(accountId).userId(userId).build();

        when(accountRepository.findByIdAndUserId(accountId, userId)).thenReturn(Optional.of(account));
        when(accountRepository.countTransactionsByAccountId(accountId)).thenReturn(5L); // Has transactions

        assertThatThrownBy(() -> accountService.deleteAccount(userId, accountId))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("tidak bisa dihapus karena memiliki transaksi terkait");

        verify(accountRepository, never()).delete(any(Account.class));
    }

    @Test
    void should_deleteAccount_when_no_transactions() {
        UUID userId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        Account account = Account.builder().id(accountId).userId(userId).build();

        when(accountRepository.findByIdAndUserId(accountId, userId)).thenReturn(Optional.of(account));
        when(accountRepository.countTransactionsByAccountId(accountId)).thenReturn(0L); // No transactions

        accountService.deleteAccount(userId, accountId);

        verify(accountRepository).delete(account);
    }
}
