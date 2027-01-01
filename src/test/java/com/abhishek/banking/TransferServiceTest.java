package com.abhishek.banking;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

class TransferServiceTest {

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final TransferService service = new TransferService(jdbc);

    private void stubAccount(String accountId, long balancePaise) {
        when(jdbc.queryForObject(
                eq("SELECT id, balance_paise FROM accounts WHERE id = ? FOR UPDATE"),
                ArgumentMatchers.<RowMapper<Account>>any(),
                eq(accountId)))
                .thenReturn(new Account(accountId, balancePaise));
    }

    @Test
    void transferWritesExactDebitCreditAndLedger() {
        stubAccount("A", 100_000);
        stubAccount("B", 50_000);

        service.transferById("A", "B", 10_000);

        verify(jdbc).update(
                eq("UPDATE accounts SET balance_paise = balance_paise - ? WHERE id = ?"),
                eq(10_000L), eq("A"));
        verify(jdbc).update(
                eq("UPDATE accounts SET balance_paise = balance_paise + ? WHERE id = ?"),
                eq(10_000L), eq("B"));
        verify(jdbc).update(
                eq("INSERT INTO ledger_entries (account_id, amount_paise) VALUES (?, ?)"),
                eq("A"), eq(-10_000L));
        verify(jdbc).update(
                eq("INSERT INTO ledger_entries (account_id, amount_paise) VALUES (?, ?)"),
                eq("B"), eq(10_000L));
    }

    @Test
    void transferBiggerThanBalanceIsRejectedAndWritesNothing() {
        stubAccount("A", 5_000);
        stubAccount("B", 50_000);

        assertThrows(IllegalArgumentException.class,
                () -> service.transferById("A", "B", 10_000));

        verify(jdbc, never()).update(anyString(), any(), any());
    }

    @Test
    void repeatedIdempotencyKeyDoesNotMoveMoneyAgain() {
        when(jdbc.queryForObject(
                eq("SELECT COUNT(*) FROM idempotency_keys WHERE idempotency_key = ?"),
                eq(Integer.class),
                eq("pay-test-1")))
                .thenReturn(1);

        boolean moved = service.transferOnce("pay-test-1", "A", "B", 10_000);

        assertFalse(moved);
    }
}
