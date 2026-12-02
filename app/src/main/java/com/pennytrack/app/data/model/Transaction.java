package com.pennytrack.app.data.model;

public class Transaction {

    public static final String DEBIT = "DEBIT";
    public static final String CREDIT = "CREDIT";

    public String id;
    public String type;
    public double amount;
    public String categoryId;
    public String categoryName;
    public String categoryIcon;
    public String accountName;
    public String description;
    public long date;
    public long createdAt;
    public long updatedAt;

    public boolean isCredit() {
        return CREDIT.equals(type);
    }

    public String displayCategory() {
        return categoryName == null || categoryName.isEmpty() ? "Uncategorized" : categoryName;
    }

    public String title() {
        if (description != null && !description.trim().isEmpty()) {
            return description.trim();
        }
        return displayCategory();
    }

    public Transaction copy() {
        Transaction t = new Transaction();
        t.id = id;
        t.type = type;
        t.amount = amount;
        t.categoryId = categoryId;
        t.categoryName = categoryName;
        t.categoryIcon = categoryIcon;
        t.accountName = accountName;
        t.description = description;
        t.date = date;
        t.createdAt = createdAt;
        t.updatedAt = updatedAt;
        return t;
    }
}
