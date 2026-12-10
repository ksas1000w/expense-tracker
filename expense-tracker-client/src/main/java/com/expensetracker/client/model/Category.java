package com.expensetracker.client.model;

import java.time.LocalDateTime;

public class Category {
    private Long id;
    private String name;
    // Fix: server sends color; without the field Jackson silently drops it
    private String color;
    private LocalDateTime createdAt;

    public Category() {}
    public Category(Long id, String name) { this.id = id; this.name = name; }
    public Category(Long id, String name, String color) { this.id = id; this.name = name; this.color = color; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() { return name; }
}
