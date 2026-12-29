# Secure Banking Transaction System

A Java-based banking transaction system focused on correctness and safety:
validated transfers, double-entry ledger accounting, transaction history,
and account lookup by ID.

## The Problem

In a real payment system, money must never be created, lost, or moved twice.
If a transfer fails, balances must remain unchanged. If it succeeds, there
must be a complete and auditable record of where the money went.

## Current Features

- **Validated transfers** — amount, same-account, and balance checks run
  before any money moves. A failed transfer changes nothing.
- **Double-entry ledger** — every transfer writes two entries: a debit
  (negative) for the sender and a credit (positive) for the receiver.
  The entries always sum to zero.
- **Transaction history** — filter the full ledger to one account,
  like a bank statement.
- **Account register** — accounts are stored in a HashMap keyed by
  account ID for fast lookup. Unknown IDs are rejected with
  "Account not found".
- **Transfer by account ID** — both accounts are resolved before the
  transfer runs, so an invalid ID stops the payment before money moves.
- **Money as paise** — amounts are stored as `long` paise, never as
  floating-point, to avoid rounding errors.

## Tech Stack

- Java 21
- Git and GitHub

## How to Run

    javac Main.java
    java Main

Expected output:

    PASS: A=Rs800 B=Rs700, over-balance transfer rejected, history correct, register correct, transfer-by-id correct

## Roadmap

- [ ] Spring Boot REST API
- [ ] PostgreSQL persistence
- [ ] Database transactions and locking under concurrent transfers
- [ ] Idempotency: a retried payment request must not charge twice
- [ ] JWT authentication
- [ ] Fraud checks and Redis rate limiting
- [ ] Docker setup and deployment
- [ ] JUnit test suite

## Author

Abhishek Maity — Computer Science student building industry-level
backend projects.
