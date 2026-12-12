package com.expensetracker.server.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "expenses")
public class Expense {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Fix: no validation; negative/absent amounts reached the DB layer as 500
    @NotNull(message = "укажите сумму")
    @DecimalMin(value = "0.00", message = "сумма должна быть неотрицательной")
    @Digits(integer = 10, fraction = 2, message = "сумма должна содержать не более 2 знаков после запятой")
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Size(max = 1000, message = "описание должно быть не длиннее 1000 символов")
    @Column(columnDefinition = "TEXT")
    private String description;

    @NotNull(message = "укажите дату расхода")
    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;

    // Fix: LAZY proxy cannot be serialized by Jackson without the hibernate module;
    // every GET/PUT returning an expense failed with IllegalArgumentException.
    // EAGER is the simple, correct choice for this small app.
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    // getters/setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDate getExpenseDate() { return expenseDate; }
    public void setExpenseDate(LocalDate expenseDate) { this.expenseDate = expenseDate; }
    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
