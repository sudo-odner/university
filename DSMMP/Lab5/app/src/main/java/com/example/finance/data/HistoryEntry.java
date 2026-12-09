package com.example.finance.data;

/** A row from either the expense ledger or the account movements ledger. */
public class HistoryEntry {
    public static final int EXPENSE = 1;
    public static final int DEPOSIT = 2;
    public static final int TRANSFER = 3;

    public long id, createdAt, amount;
    public int kind;
    public Long accountId, destinationId, categoryId;
    public String accountName, destinationName, categoryName, description;
    public boolean appliedToBalance;
}
