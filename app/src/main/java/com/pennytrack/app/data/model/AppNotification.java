package com.pennytrack.app.data.model;

public class AppNotification {

    public static final String TYPE_BUDGET_NEAR = "BUDGET_NEAR";
    public static final String TYPE_BUDGET_OVER = "BUDGET_OVER";
    public static final String TYPE_REMINDER = "REMINDER";
    public static final String TYPE_INSIGHT = "INSIGHT";

    public String id;
    public String type;
    public String title;
    public String message;
    public String categoryId;
    public boolean read;
    public long createdAt;
    public long updatedAt;
}
