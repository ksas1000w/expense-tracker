package com.expensetracker.server.service;

import com.expensetracker.server.model.Category;
import com.expensetracker.server.model.Expense;
import com.expensetracker.server.repository.CategoryRepository;
import com.expensetracker.server.repository.ExpenseRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class ExpenseService {
    private final ExpenseRepository repo;
    private final CategoryRepository categories;

    public ExpenseService(ExpenseRepository repo, CategoryRepository categories) {
        this.repo = repo;
        this.categories = categories;
    }

    public List<Expense> findAll() { return repo.findAll(); }

    public Optional<Expense> findById(Long id) { return repo.findById(id); }

    /**
     * Fix: the request JSON carries only {category:{id:N}}; saving it as-is produced
     * responses with "name": null and relied on a DB foreign-key error. Resolve the
     * category from the repository first: a clean JSON response and an explicit
     * "unknown category" error for a bad reference.
     */
    public Expense save(Expense e) {
        // Fix: same as categories - a client-sent createdAt:null must not reach the DB
        if (e.getCreatedAt() == null) {
            e.setCreatedAt(java.time.LocalDateTime.now());
        }
        if (e.getCategory() != null && e.getCategory().getId() != null) {
            Category managed = categories.findById(e.getCategory().getId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Неизвестная категория (id=" + e.getCategory().getId() + ")"));
            e.setCategory(managed);
        }
        return repo.save(e);
    }

    /** Fix: return false instead of throwing EmptyResultDataAccessException -> 404, not 500 */
    public boolean delete(Long id) {
        if (!repo.existsById(id)) {
            return false;
        }
        repo.deleteById(id);
        return true;
    }

    public List<Expense> findByDateRange(LocalDate start, LocalDate end) { return repo.findByExpenseDateBetween(start, end); }
}
