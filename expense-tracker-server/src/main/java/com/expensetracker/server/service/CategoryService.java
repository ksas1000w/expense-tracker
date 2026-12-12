package com.expensetracker.server.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.expensetracker.server.model.Category;
import com.expensetracker.server.repository.CategoryRepository;

@Service
public class CategoryService {
    private final CategoryRepository repo;
    public CategoryService(CategoryRepository repo) { this.repo = repo; }
    public List<Category> findAll() { return repo.findAll(); }
    public Optional<Category> findById(Long id) { return repo.findById(id); }

    public Category save(Category c) {
        if (c.getCreatedAt() == null) {
            c.setCreatedAt(LocalDateTime.now());
        }
        return repo.save(c);
    }
}
