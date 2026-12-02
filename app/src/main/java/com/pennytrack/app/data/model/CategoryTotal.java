package com.pennytrack.app.data.model;

public class CategoryTotal {

    public String categoryId;
    public String name;
    public String icon;
    public double amount;

    public String displayName() {
        return name == null || name.isEmpty() ? "Uncategorized" : name;
    }
}
