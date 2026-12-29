package com.abhishek.banking;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class TransferService {
    private final List<LedgerEntry> ledger = new ArrayList<>();
    private final Map<String, Account> accounts = new HashMap<>();

    public TransferService() {
        register(new Account("A", 100_000));
        register(new Account("B", 50_000));
    }

    public void register(Account account) {
        accounts.put(account.id(), account);
    }

    public Account find(String accountId) {
        Account account = accounts.get(accountId);
        if (account == null) {
            throw new IllegalArgumentException("Account not found: " + accountId);
        }
        return account;
    }

    public void transferById(String fromId, String toId, long amountPaise) {
        Account from = find(fromId);
        Account to = find(toId);
        transfer(from, to, amountPaise);
    }

    private void transfer(Account from, Account to, long amountPaise) {
        if (amountPaise <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }
        if (from.id().equals(to.id())) {
            throw new IllegalArgumentException("Cannot transfer to same account");
        }
        if (from.balancePaise() < amountPaise) {
            throw new IllegalArgumentException("Insufficient balance");
        }
        from.debit(amountPaise);
        to.credit(amountPaise);
        ledger.add(new LedgerEntry(from.id(), -amountPaise));
        ledger.add(new LedgerEntry(to.id(), amountPaise));
    }

    public List<LedgerEntry> history(String accountId) {
        find(accountId);
        List<LedgerEntry> result = new ArrayList<>();
        for (LedgerEntry entry : ledger) {
            if (entry.accountId().equals(accountId)) {
                result.add(entry);
            }
        }
        return result;
    }
}
