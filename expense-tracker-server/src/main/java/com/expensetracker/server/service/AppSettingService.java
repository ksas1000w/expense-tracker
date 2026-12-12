package com.expensetracker.server.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.expensetracker.server.model.AppSetting;
import com.expensetracker.server.repository.AppSettingRepository;


@Service
public class AppSettingService {
    public static final String KEY_MONTHLY_BUDGET = "monthly_budget";

    private final AppSettingRepository repo;

    public AppSettingService(AppSettingRepository repo) { this.repo = repo; }

    public Optional<BigDecimal> getMonthlyBudget() {
        return repo.findByKey(KEY_MONTHLY_BUDGET).map(AppSetting::getValue);
    }

    public BigDecimal setMonthlyBudget(BigDecimal value) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException("Бюджет должен быть неотрицательным числом");
        }
        AppSetting setting = repo.findByKey(KEY_MONTHLY_BUDGET)
                .orElseGet(() -> {
                    AppSetting s = new AppSetting();
                    s.setKey(KEY_MONTHLY_BUDGET);
                    return s;
                });
        setting.setValue(value);
        setting.setUpdatedAt(LocalDateTime.now());
        return repo.save(setting).getValue();
    }
}
