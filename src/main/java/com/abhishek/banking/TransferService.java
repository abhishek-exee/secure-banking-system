package com.abhishek.banking;

import java.util.List;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransferService {

    private final JdbcTemplate jdbc;

    public TransferService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Account find(String accountId) {
        try {
            return jdbc.queryForObject(
                    "SELECT id, balance_paise FROM accounts WHERE id = ?",
                    (rs, rowNum) -> new Account(rs.getString("id"), rs.getLong("balance_paise")),
                    accountId);
        } catch (EmptyResultDataAccessException e) {
            throw new IllegalArgumentException("Account not found: " + accountId);
        }
    }

    private Account findForUpdate(String accountId) {
        try {
            return jdbc.queryForObject(
                    "SELECT id, balance_paise FROM accounts WHERE id = ? FOR UPDATE",
                    (rs, rowNum) -> new Account(rs.getString("id"), rs.getLong("balance_paise")),
                    accountId);
        } catch (EmptyResultDataAccessException e) {
            throw new IllegalArgumentException("Account not found: " + accountId);
        }
    }

    @Transactional
    public void transferById(String fromId, String toId, long amountPaise) {
        if (amountPaise <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        if (fromId.equals(toId)) {
            throw new IllegalArgumentException("Cannot transfer to same account");
        }

        String firstId = fromId.compareTo(toId) < 0 ? fromId : toId;
        String secondId = fromId.compareTo(toId) < 0 ? toId : fromId;
        Account first = findForUpdate(firstId);
        Account second = findForUpdate(secondId);
        Account from = fromId.equals(first.id()) ? first : second;

        if (from.balancePaise() < amountPaise) {
            throw new IllegalArgumentException("Insufficient balance");
        }

        jdbc.update("UPDATE accounts SET balance_paise = balance_paise - ? WHERE id = ?",
                amountPaise, fromId);
        jdbc.update("UPDATE accounts SET balance_paise = balance_paise + ? WHERE id = ?",
                amountPaise, toId);
        jdbc.update("INSERT INTO ledger_entries (account_id, amount_paise) VALUES (?, ?)",
                fromId, -amountPaise);
        jdbc.update("INSERT INTO ledger_entries (account_id, amount_paise) VALUES (?, ?)",
                toId, amountPaise);
    }

    @Transactional
    public boolean transferOnce(String idempotencyKey, String fromId, String toId, long amountPaise) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("Idempotency-Key is required");
        }
        Integer existing = jdbc.queryForObject(
                "SELECT COUNT(*) FROM idempotency_keys WHERE idempotency_key = ?",
                Integer.class, idempotencyKey);
        if (existing != null && existing > 0) {
            return false;
        }
        jdbc.update(
                "INSERT INTO idempotency_keys (idempotency_key, from_id, to_id, amount_paise) VALUES (?, ?, ?, ?)",
                idempotencyKey, fromId, toId, amountPaise);
        transferById(fromId, toId, amountPaise);
        return true;
    }

    public List<LedgerEntry> history(String accountId) {
        find(accountId);
        return jdbc.query(
                "SELECT account_id, amount_paise FROM ledger_entries WHERE account_id = ? ORDER BY id",
                (rs, rowNum) -> new LedgerEntry(rs.getString("account_id"), rs.getLong("amount_paise")),
                accountId);
    }
}
