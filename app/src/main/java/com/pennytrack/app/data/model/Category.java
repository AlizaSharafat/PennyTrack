package com.pennytrack.app.data.model;

public class Category {

    public String id;
    public String name;
    public String type;
    public String icon;
    public double budget;
    public long createdAt;
    public long updatedAt;

    public Category() {
    }

    public Category(String id, String name, String type, String icon) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.icon = icon;
    }

    @Override
    public String toString() {
        return name;
    }
}
