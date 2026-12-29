import java.util.*;

class Account {
    private final String id;
    private long balancePaise;

    Account(String id, long balancePaise) {
        this.id = id;
        this.balancePaise = balancePaise;
    }

    String id() {
        return id;
    }

    long balancePaise() {
        return balancePaise;
    }

    void debit(long amount) {
        balancePaise -= amount;
    }

    void credit(long amount) {
        balancePaise += amount;
    }
}

record LedgerEntry(String accountId, long amountPaise) {
}

class TransferService {
    private final List<LedgerEntry> ledger = new ArrayList<>();
    private final Map<String, Account> accounts = new HashMap<>();

    void transfer(Account from, Account to, long amountPaise) {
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

    List<LedgerEntry> ledger() {
        return List.copyOf(ledger);
    }

    List<LedgerEntry> history(String accountId) {
        List<LedgerEntry> result = new ArrayList<>();
        for (LedgerEntry entry : ledger) {
            if (entry.accountId().equals(accountId)) {
                result.add(entry);
            }
        }
        return result;
    }

    void register(Account account) {
        accounts.put(account.id(), account);
    }

    Account find(String accountId) {
        Account account = accounts.get(accountId);
        if (account == null) {
            throw new IllegalArgumentException("Account not found: " + accountId);
        }
        return account;
    }

    void transferById(String fromId, String toId, long amountPaise) {
        Account from = find(fromId);
        Account to = find(toId);
        transfer(from, to, amountPaise);
    }
}

public class Main {
    public static void main(String[] args) {
        Account a = new Account("A", 100_000); // Rs 1000
        Account b = new Account("B", 50_000); // Rs 500
        TransferService service = new TransferService();

        service.transfer(a, b, 20_000); // Rs 200
        check(a.balancePaise() == 80_000, "A should be Rs 800");
        check(b.balancePaise() == 70_000, "B should be Rs 700");

        boolean rejected = false;
        try {
            service.transfer(a, b, 90_000);
        } catch (IllegalArgumentException e) {
            rejected = true;
        }
        check(rejected, "Over-balance transfer must be rejected");
        check(a.balancePaise() == 80_000 && b.balancePaise() == 70_000,
                "Failed transfer must change nothing");

        check(service.ledger().size() == 2, "Ledger must have 2 entries");
        check(service.ledger().get(0).accountId().equals("A")
                && service.ledger().get(0).amountPaise() == -20_000,
                "First entry must be A -Rs200");
        check(service.ledger().get(1).accountId().equals("B")
                && service.ledger().get(1).amountPaise() == 20_000,
                "Second entry must be B +Rs200");

        check(service.history("A").size() == 1, "A history must have 1 entry");
        check(service.history("A").get(0).amountPaise() == -20_000,
                "A history must show -Rs200");
        check(service.history("B").size() == 1, "B history must have 1 entry");
        check(service.history("B").get(0).amountPaise() == 20_000,
                "B history must show +Rs200");
        service.register(a);
        service.register(b);
        check(service.find("A") == a, "Find A must return account A");
        check(service.find("B").balancePaise() == 70_000,
                "Find B must return B with Rs 700");

        boolean notFound = false;
        try {
            service.find("X");
        } catch (IllegalArgumentException e) {
            notFound = true;
        }
        check(notFound, "Find X must say account not found");

        service.transferById("A", "B", 10_000); // Rs 100
        check(a.balancePaise() == 70_000, "A should be Rs 700 after transfer by ID");
        check(b.balancePaise() == 80_000, "B should be Rs 800 after transfer by ID");
        check(service.ledger().size() == 4, "Ledger must have 4 entries now");

        boolean wrongIdRejected = false;
        try {
            service.transferById("A", "X", 10_000);
        } catch (IllegalArgumentException e) {
            wrongIdRejected = true;
        }
        check(wrongIdRejected, "Transfer to X must be rejected");
        check(a.balancePaise() == 70_000 && b.balancePaise() == 80_000,
                "Wrong-ID transfer must change nothing");

        System.out.println("PASS: A=Rs800 B=Rs700, over-balance transfer rejected, history correct, register correct, transfer-by-id correct");
    }

    static void check(boolean ok, String message) {
        if (!ok) {
            throw new AssertionError(message);
        }
    }
}