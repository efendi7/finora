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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock private TransactionRepository transactionRepository;
    @Mock private AccountRepository accountRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private UserStreakRepository userStreakRepository;
    @Mock private TransactionMapper transactionMapper;

    @InjectMocks private TransactionService transactionService;

    @Test
    void should_createExpense_when_balanceSufficient() {
        UUID userId = UUID.randomUUID();
        UUID accId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        Account account = Account.builder().id(accId).userId(userId).balance(BigDecimal.valueOf(1000)).build();
        Category category = Category.builder().id(catId).userId(userId).isDefault(false).build();
        TransactionRequest request = new TransactionRequest(accId, catId, null, TransactionType.EXPENSE, BigDecimal.valueOf(400), LocalDateTime.now(), "Makan");

        when(accountRepository.findByIdAndUserId(accId, userId)).thenReturn(Optional.of(account));
        when(categoryRepository.findById(catId)).thenReturn(Optional.of(category));
        when(userStreakRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> i.getArgument(0));

        transactionService.createTransaction(userId, request);

        assertThat(account.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(600)); // 1000 - 400 = 600
        verify(accountRepository).save(account);
        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    void should_throwInsufficientBalanceException_when_balanceInsufficient() {
        UUID userId = UUID.randomUUID();
        UUID accId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        Account account = Account.builder().id(accId).userId(userId).balance(BigDecimal.valueOf(100)).build();
        Category category = Category.builder().id(catId).userId(userId).isDefault(false).build();
        TransactionRequest request = new TransactionRequest(accId, catId, null, TransactionType.EXPENSE, BigDecimal.valueOf(400), LocalDateTime.now(), "Makan");

        when(accountRepository.findByIdAndUserId(accId, userId)).thenReturn(Optional.of(account));
        when(categoryRepository.findById(catId)).thenReturn(Optional.of(category));

        assertThatThrownBy(() -> transactionService.createTransaction(userId, request))
                .isInstanceOf(InsufficientBalanceException.class)
                .hasMessage("Saldo tidak cukup");

        assertThat(account.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(100)); // Unchanged
        verify(accountRepository, never()).save(any(Account.class));
    }

    @Test
    void should_createIncome_when_called() {
        UUID userId = UUID.randomUUID();
        UUID accId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        Account account = Account.builder().id(accId).userId(userId).balance(BigDecimal.valueOf(100)).build();
        Category category = Category.builder().id(catId).userId(userId).isDefault(false).build();
        TransactionRequest request = new TransactionRequest(accId, catId, null, TransactionType.INCOME, BigDecimal.valueOf(400), LocalDateTime.now(), "Gaji");

        when(accountRepository.findByIdAndUserId(accId, userId)).thenReturn(Optional.of(account));
        when(categoryRepository.findById(catId)).thenReturn(Optional.of(category));
        when(userStreakRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> i.getArgument(0));

        transactionService.createTransaction(userId, request);

        assertThat(account.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(500)); // 100 + 400 = 500
        verify(accountRepository).save(account);
    }

    @Test
    void should_createTransfer_when_balanceSufficient() {
        UUID userId = UUID.randomUUID();
        UUID sourceAccId = UUID.randomUUID();
        UUID targetAccId = UUID.randomUUID();
        Account sourceAcc = Account.builder().id(sourceAccId).userId(userId).balance(BigDecimal.valueOf(1000)).build();
        Account targetAcc = Account.builder().id(targetAccId).userId(userId).balance(BigDecimal.valueOf(200)).build();
        TransactionRequest request = new TransactionRequest(sourceAccId, null, targetAccId, TransactionType.TRANSFER, BigDecimal.valueOf(300), LocalDateTime.now(), "Kirim");

        when(accountRepository.findByIdAndUserId(sourceAccId, userId)).thenReturn(Optional.of(sourceAcc));
        when(accountRepository.findByIdAndUserId(targetAccId, userId)).thenReturn(Optional.of(targetAcc));
        when(userStreakRepository.findByUserId(userId)).thenReturn(Optional.empty());
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> {
            Transaction tx = i.getArgument(0);
            if (tx.getId() == null) {
                tx.setId(UUID.randomUUID());
            }
            return tx;
        });

        transactionService.createTransaction(userId, request);

        assertThat(sourceAcc.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(700)); // 1000 - 300
        assertThat(targetAcc.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(500)); // 200 + 300
        verify(accountRepository).save(sourceAcc);
        verify(accountRepository).save(targetAcc);
        verify(transactionRepository, times(3)).save(any(Transaction.class)); // 1 expense, 1 income, 1 update expense pair
    }

    @Test
    void should_updateExpenseAmount_when_called() {
        UUID userId = UUID.randomUUID();
        UUID accId = UUID.randomUUID();
        UUID catId = UUID.randomUUID();
        UUID txId = UUID.randomUUID();
        Account account = Account.builder().id(accId).userId(userId).balance(BigDecimal.valueOf(600)).build();
        Category category = Category.builder().id(catId).userId(userId).isDefault(false).build();
        Transaction existingTx = Transaction.builder().id(txId).accountId(accId).categoryId(catId).type(TransactionType.EXPENSE).amount(BigDecimal.valueOf(400)).build();
        TransactionRequest updateRequest = new TransactionRequest(accId, catId, null, TransactionType.EXPENSE, BigDecimal.valueOf(500), LocalDateTime.now(), "Makan");

        when(accountRepository.findAllByUserId(userId)).thenReturn(List.of(account));
        when(transactionRepository.findByIdAndAccountIdIn(txId, List.of(accId))).thenReturn(Optional.of(existingTx));
        when(categoryRepository.findById(catId)).thenReturn(Optional.of(category));
        when(accountRepository.findById(accId)).thenReturn(Optional.of(account));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> i.getArgument(0));

        transactionService.updateTransaction(userId, txId, updateRequest);

        assertThat(account.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(500));
        verify(accountRepository).save(account);
    }

    @Test
    void should_throwBusinessRuleException_when_updatingTransfer() {
        UUID userId = UUID.randomUUID();
        UUID accId = UUID.randomUUID();
        UUID txId = UUID.randomUUID();
        Transaction existingTx = Transaction.builder().id(txId).accountId(accId).type(TransactionType.TRANSFER).amount(BigDecimal.valueOf(400)).build();
        TransactionRequest updateRequest = new TransactionRequest(accId, null, null, TransactionType.EXPENSE, BigDecimal.valueOf(500), LocalDateTime.now(), "Edit");

        when(accountRepository.findAllByUserId(userId)).thenReturn(List.of(Account.builder().id(accId).build()));
        when(transactionRepository.findByIdAndAccountIdIn(txId, List.of(accId))).thenReturn(Optional.of(existingTx));

        assertThatThrownBy(() -> transactionService.updateTransaction(userId, txId, updateRequest))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Transaksi bertipe TRANSFER tidak dapat diubah");
    }

    @Test
    void should_deleteExpense_and_revertBalance() {
        UUID userId = UUID.randomUUID();
        UUID accId = UUID.randomUUID();
        UUID txId = UUID.randomUUID();
        Account account = Account.builder().id(accId).userId(userId).balance(BigDecimal.valueOf(600)).build();
        Transaction existingTx = Transaction.builder().id(txId).accountId(accId).type(TransactionType.EXPENSE).amount(BigDecimal.valueOf(400)).build();

        when(accountRepository.findAllByUserId(userId)).thenReturn(List.of(account));
        when(transactionRepository.findByIdAndAccountIdIn(txId, List.of(accId))).thenReturn(Optional.of(existingTx));
        when(accountRepository.findById(accId)).thenReturn(Optional.of(account));

        transactionService.deleteTransaction(userId, txId);

        assertThat(account.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(1000));
        verify(accountRepository).save(account);
        verify(transactionRepository).delete(existingTx);
    }

    @Test
    void should_deleteTransfer_and_revertBothBalances() {
        UUID userId = UUID.randomUUID();
        UUID sourceAccId = UUID.randomUUID();
        UUID targetAccId = UUID.randomUUID();
        UUID sourceTxId = UUID.randomUUID();
        UUID targetTxId = UUID.randomUUID();

        Account sourceAcc = Account.builder().id(sourceAccId).userId(userId).balance(BigDecimal.valueOf(700)).build();
        Account targetAcc = Account.builder().id(targetAccId).userId(userId).balance(BigDecimal.valueOf(500)).build();

        Transaction sourceTx = Transaction.builder().id(sourceTxId).accountId(sourceAccId).transferPairId(targetTxId).type(TransactionType.TRANSFER).amount(BigDecimal.valueOf(300)).build();
        Transaction targetTx = Transaction.builder().id(targetTxId).accountId(targetAccId).transferPairId(sourceTxId).type(TransactionType.TRANSFER).amount(BigDecimal.valueOf(300)).build();

        when(accountRepository.findAllByUserId(userId)).thenReturn(List.of(sourceAcc, targetAcc));
        when(transactionRepository.findByIdAndAccountIdIn(sourceTxId, List.of(sourceAccId, targetAccId))).thenReturn(Optional.of(sourceTx));
        when(transactionRepository.findById(targetTxId)).thenReturn(Optional.of(targetTx));
        when(accountRepository.findById(sourceAccId)).thenReturn(Optional.of(sourceAcc));
        when(accountRepository.findById(targetAccId)).thenReturn(Optional.of(targetAcc));

        transactionService.deleteTransaction(userId, sourceTxId);

        assertThat(sourceAcc.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(1000));
        assertThat(targetAcc.getBalance()).isEqualByComparingTo(BigDecimal.valueOf(200));
        verify(accountRepository).save(sourceAcc);
        verify(accountRepository).save(targetAcc);
        verify(transactionRepository).delete(sourceTx);
        verify(transactionRepository).delete(targetTx);
    }
}
