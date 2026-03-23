package com.finsight.controller;

import com.finsight.model.dto.ExpenseDTOs;
import com.finsight.service.ExpenseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Expense CRUD REST API.
 *
 * Note: userId is passed as a path variable for simplicity (portfolio demo).
 * In production, extract userId from JWT token in a security filter.
 */
@RestController
@RequestMapping("/api/v1/users/{userId}/expenses")
@RequiredArgsConstructor
public class ExpenseController {

    private final ExpenseService expenseService;

    @PostMapping
    public ResponseEntity<ExpenseDTOs.Response> create(
            @PathVariable Long userId,
            @Valid @RequestBody ExpenseDTOs.CreateRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(expenseService.create(userId, request));
    }

    @GetMapping
    public ResponseEntity<List<ExpenseDTOs.Response>> getAll(
            @PathVariable Long userId) {

        return ResponseEntity.ok(expenseService.getAll(userId));
    }

    @GetMapping("/{expenseId}")
    public ResponseEntity<ExpenseDTOs.Response> getById(
            @PathVariable Long userId,
            @PathVariable Long expenseId) {

        return ResponseEntity.ok(expenseService.getById(userId, expenseId));
    }

    @PutMapping("/{expenseId}")
    public ResponseEntity<ExpenseDTOs.Response> update(
            @PathVariable Long userId,
            @PathVariable Long expenseId,
            @RequestBody ExpenseDTOs.UpdateRequest request) {

        return ResponseEntity.ok(expenseService.update(userId, expenseId, request));
    }

    @DeleteMapping("/{expenseId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long userId,
            @PathVariable Long expenseId) {

        expenseService.delete(userId, expenseId);
        return ResponseEntity.noContent().build();
    }
}
