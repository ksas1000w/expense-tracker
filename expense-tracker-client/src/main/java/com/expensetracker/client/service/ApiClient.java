package com.expensetracker.client.service;

import com.expensetracker.client.model.Category;
import com.expensetracker.client.model.Expense;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

public class ApiClient {
    // Fix: read once; expose to the UI so error messages can show the real URL
    private static final String BASE_URL = System.getenv().getOrDefault("EXPENSE_API_URL", "http://localhost:8080/api");
    private final HttpClient http;
    private final ObjectMapper mapper;

    public static String getBaseUrl() { return BASE_URL; }

    public ApiClient() {
        this.http = HttpClient.newHttpClient();
        this.mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        // Fix: JSR-310 writes dates as arrays [2026,12,9] by default; the server expects ISO strings
        mapper.disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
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
        throw new IOException("GET failed: " + resp.statusCode() + " " + resp.body());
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
        throw new IOException("GET list failed: " + resp.statusCode());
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
        throw new IOException("POST failed: " + resp.statusCode() + " " + resp.body());
    }

    private void delete(String path) throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .DELETE()
                .build();
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() >= 400) {
            throw new IOException("DELETE failed: " + resp.statusCode());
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
            throw new IOException("Cannot update an expense without id");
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
        throw new IOException("PUT failed: " + resp.statusCode() + " " + resp.body());
    }

    /** Fix: server-side /filter endpoint existed but no client method used it. */
    public List<Expense> getExpenses(LocalDate from, LocalDate to) throws IOException, InterruptedException {
        if (from == null || to == null) throw new IOException("from and to dates are required");
        return getList("/expenses/filter?from=" + from + "&to=" + to, new TypeReference<List<Expense>>() {});
    }

    public void deleteExpense(Long id) throws IOException, InterruptedException {
        delete("/expenses/" + id);
    }
}
