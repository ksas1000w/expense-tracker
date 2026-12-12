package com.expensetracker.client.service;

import com.expensetracker.client.model.Category;
import com.expensetracker.client.model.Expense;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

public class ApiClient {
    private static final String BASE_URL = System.getenv().getOrDefault("EXPENSE_API_URL", "http://localhost:8080/api");
    private final HttpClient http;
    private final ObjectMapper mapper;

    public static String getBaseUrl() { return BASE_URL; }

    public ApiClient() {
        this.http = HttpClient.newHttpClient();
        this.mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    private String extractMessage(HttpResponse<String> resp) {
        try {
            var node = mapper.readTree(resp.body());
            if (node != null && node.hasNonNull("message")) {
                return node.get("message").asText();
            }
        } catch (Exception ignored) {
        }
        return "HTTP " + resp.statusCode();
    }

    private <T> T get(String path, Class<T> clazz) throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .header("Accept", "application/json")
                .GET()
                .build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
            return mapper.readValue(resp.body(), clazz);
        }
        throw new IOException("Ошибка GET: " + extractMessage(resp));
    }

    private <T> List<T> getList(String path, TypeReference<List<T>> typeRef) throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .header("Accept", "application/json")
                .GET()
                .build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
            return mapper.readValue(resp.body(), typeRef);
        }
        throw new IOException("Ошибка GET (список): " + extractMessage(resp));
    }

    private <T> T post(String path, Object body, Class<T> clazz) throws IOException, InterruptedException {
        String json = mapper.writeValueAsString(body);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
            return mapper.readValue(resp.body(), clazz);
        }
        throw new IOException("Ошибка POST: " + extractMessage(resp));
    }

    private void delete(String path) throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .DELETE()
                .build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() >= 400) {
            throw new IOException("Ошибка DELETE: " + extractMessage(resp));
        }
    }

    public List<Category> getCategories() throws IOException, InterruptedException {
        return getList("/categories", new TypeReference<List<Category>>() {});
    }

    public Category createCategory(Category cat) throws IOException, InterruptedException {
        return post("/categories", cat, Category.class);
    }

    public List<Expense> getExpenses() throws IOException, InterruptedException {
        return getList("/expenses", new TypeReference<List<Expense>>() {});
    }

    public Expense createExpense(Expense exp) throws IOException, InterruptedException {
        return post("/expenses", exp, Expense.class);
    }

    /** Fix: PUT was missing; editing an existing expense was impossible. */
    public Expense updateExpense(Expense exp) throws IOException, InterruptedException {
        if (exp == null || exp.getId() == null) {
            throw new IOException("Нельзя обновить расход без id");
        }
        String json = mapper.writeValueAsString(exp);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/expenses/" + exp.getId()))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
            return mapper.readValue(resp.body(), Expense.class);
        }
        throw new IOException("Ошибка PUT: " + extractMessage(resp));
    }

    public List<Expense> getExpenses(LocalDate from, LocalDate to) throws IOException, InterruptedException {
        if (from == null || to == null) throw new IOException("Нужны обе даты: from и to");
        return getList("/expenses/filter?from=" + from + "&to=" + to, new TypeReference<List<Expense>>() {});
    }

    public void deleteExpense(Long id) throws IOException, InterruptedException {
        delete("/expenses/" + id);
    }


    private <T> T put(String path, Object body, Class<T> clazz) throws IOException, InterruptedException {
        String json = mapper.writeValueAsString(body);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
            return mapper.readValue(resp.body(), clazz);
        }
        throw new IOException("Ошибка PUT: " + extractMessage(resp));
    }

    public BigDecimal getBudget() throws IOException, InterruptedException {
        return get("/settings/budget", BigDecimal.class);
    }

    public BigDecimal setBudget(BigDecimal value) throws IOException, InterruptedException {
        return put("/settings/budget", value, BigDecimal.class);
    }
}
