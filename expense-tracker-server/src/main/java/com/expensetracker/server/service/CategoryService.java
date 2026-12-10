package com.expensetracker.server.service;

import com.expensetracker.server.model.Category;
import com.expensetracker.server.repository.CategoryRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class CategoryService {
    private final CategoryRepository repo;
    public CategoryService(CategoryRepository repo) { this.repo = repo; }
    public List<Category> findAll() { return repo.findAll(); }
    public Optional<Category> findById(Long id) { return repo.findById(id); }

    /**
     * Fix: when the client sends createdAt:null Jackson overwrites the field initializer,
     * and the insert fails with 'null value in column created_at' (23502), surfaced as 409.
     * Set it server-side on create.
     */
    public Category save(Category c) {
        if (c.getCreatedAt() == null) {
            c.setCreatedAt(LocalDateTime.now());
        }
        return repo.save(c);
    }
}
