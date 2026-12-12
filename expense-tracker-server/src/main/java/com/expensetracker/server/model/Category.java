package com.expensetracker.server.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

@Entity
@Table(name = "categories")
public class Category {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Fix: no validation before; empty/duplicate names went straight to the DB
    @NotBlank(message = "укажите название категории (поле не должно быть пустым)")
    @Size(max = 100, message = "название категории должно быть не длиннее 100 символов")
    @Column(nullable = false, unique = true, length = 100)
    private String name;

    // Fix: color was not constrained; #RGB / #RRGGBB is the expected UI format
    @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "цвет должен быть в формате RGB-кода, например #4CAF50")
    @Column(length = 7)
    private String color;

    // Fix: column created_at exists in the expected schema; keep the entity consistent with the client contract
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    // getters/setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
