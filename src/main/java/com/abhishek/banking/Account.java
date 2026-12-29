package com.abhishek.banking;

public class Account {
    private final String id;
    private long balancePaise;

    public Account(String id, long balancePaise) {
        this.id = id;
        this.balancePaise = balancePaise;
    }

    public String id() { return id; }
    public long balancePaise() { return balancePaise; }
    void debit(long amountPaise) { balancePaise -= amountPaise; }
    void credit(long amountPaise) { balancePaise += amountPaise; }
}
