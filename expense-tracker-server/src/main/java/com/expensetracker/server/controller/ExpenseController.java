package com.expensetracker.server.controller;

import com.expensetracker.server.model.Expense;
import com.expensetracker.server.service.ExpenseService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/expenses")
public class ExpenseController {
    private final ExpenseService service;
    public ExpenseController(ExpenseService service) { this.service = service; }

    @GetMapping
    public List<Expense> findAll() { return service.findAll(); }

    @GetMapping("/{id}")
    public ResponseEntity<Expense> getOne(@PathVariable("id") Long id) {
        return service.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Expense> create(@Valid @RequestBody Expense e) {
        Expense saved = service.save(e);
        // Fix: 201 Created + Location instead of 200
        return ResponseEntity
                .created(URI.create("/api/expenses/" + saved.getId()))
                .body(saved);
    }

    // Fix: PUT endpoint was missing; the client could create and delete but never edit
    @PutMapping("/{id}")
    public ResponseEntity<Expense> update(@PathVariable("id") Long id, @Valid @RequestBody Expense incoming) {
        return service.findById(id)
                .map(existing -> {
                    existing.setAmount(incoming.getAmount());
                    existing.setDescription(incoming.getDescription());
                    existing.setExpenseDate(incoming.getExpenseDate());
                    existing.setCategory(incoming.getCategory());
                    Expense saved = service.save(existing);
                    return ResponseEntity.ok(saved);
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        // Fix: 404 for a missing id (was 500 EmptyResultDataAccessException), 204 on success
        return service.delete(id)
                ? ResponseEntity.noContent().build()
                : ResponseEntity.notFound().build();
    }

    @GetMapping("/filter")
    public List<Expense> filter(
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.findByDateRange(from, to);
    }
}
