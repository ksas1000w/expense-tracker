package com.expensetracker.server.controller;

import java.math.BigDecimal;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.expensetracker.server.service.AppSettingService;


@RestController
@RequestMapping("/api/settings")
public class SettingsController {
    private final AppSettingService service;
    public SettingsController(AppSettingService service) { this.service = service; }

    @GetMapping("/budget")
    public BigDecimal getBudget() {
        return service.getMonthlyBudget().orElse(BigDecimal.ZERO);
    }

    @PutMapping("/budget")
    public BigDecimal setBudget(@RequestBody BigDecimal value) {
        return service.setMonthlyBudget(value);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> badRequest(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(e.getMessage());
    }
}
