package com.expensetracker.server.controller;

import com.expensetracker.server.model.Category;
import com.expensetracker.server.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {
    private final CategoryService service;
    public CategoryController(CategoryService service) { this.service = service; }

    @GetMapping
    public List<Category> all() { return service.findAll(); }

    @PostMapping
    public ResponseEntity<Category> create(@Valid @RequestBody Category c) {
        Category saved = service.save(c);
        // Fix: 201 Created + Location header instead of bare 200
        return ResponseEntity
                .created(URI.create("/api/categories/" + saved.getId()))
                .body(saved);
    }

    // Fix: PUT was announced in CORS but the endpoint did not exist
    @PutMapping("/{id}")
    public ResponseEntity<Category> update(@PathVariable("id") Long id, @Valid @RequestBody Category c) {
        return service.findById(id)
                .map(existing -> {
                    existing.setName(c.getName());
                    existing.setColor(c.getColor());
                    return ResponseEntity.ok(service.save(existing));
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
