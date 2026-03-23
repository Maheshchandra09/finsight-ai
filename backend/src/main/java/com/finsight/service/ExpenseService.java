package com.finsight.service;

import com.finsight.exception.ResourceNotFoundException;
import com.finsight.model.Category;
import com.finsight.model.Expense;
import com.finsight.model.User;
import com.finsight.model.dto.AiDTOs;
import com.finsight.model.dto.ExpenseDTOs;
import com.finsight.repository.CategoryRepository;
import com.finsight.repository.ExpenseRepository;
import com.finsight.repository.UserRepository;
import com.finsight.service.ai.CategorizationService;
import com.finsight.service.ai.ExpenseIndexingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final CategorizationService categorizationService;
    private final ExpenseIndexingService indexingService;

    // ── CRUD ──────────────────────────────────────────────────────────────────

    public ExpenseDTOs.Response create(Long userId, ExpenseDTOs.CreateRequest req) {
        User user = getUser(userId);

        Expense expense = Expense.builder()
                .user(user)
                .amount(req.getAmount())
                .currency(req.getCurrency())
                .description(req.getDescription())
                .merchant(req.getMerchant())
                .transactionDate(req.getTransactionDate())
                .source(Expense.ExpenseSource.MANUAL)
                .notes(req.getNotes())
                .build();

        if (req.getTags() != null) {
            expense.setTags(req.getTags().toArray(new String[0]));
        }

        // If category provided → use it. Otherwise → AI auto-categorize.
        if (req.getCategoryId() != null) {
            Category cat = categoryRepository.findById(req.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
            expense.setCategory(cat);
            expense.setAiCategorized(false);
        } else {
            aiCategorize(expense);
        }

        Expense saved = expenseRepository.save(expense);

        // Async: index into vector store for RAG
        indexingService.indexExpense(saved);

        log.info("Created expense {} for user {}", saved.getId(), userId);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ExpenseDTOs.Response> getAll(Long userId) {
        return expenseRepository.findByUserIdOrderByTransactionDateDesc(userId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ExpenseDTOs.Response getById(Long userId, Long expenseId) {
        Expense expense = expenseRepository.findById(expenseId)
                .filter(e -> e.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found"));
        return toResponse(expense);
    }

    public ExpenseDTOs.Response update(Long userId, Long expenseId, ExpenseDTOs.UpdateRequest req) {
        Expense expense = expenseRepository.findById(expenseId)
                .filter(e -> e.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found"));

        if (req.getAmount() != null)          expense.setAmount(req.getAmount());
        if (req.getDescription() != null)     expense.setDescription(req.getDescription());
        if (req.getMerchant() != null)        expense.setMerchant(req.getMerchant());
        if (req.getTransactionDate() != null) expense.setTransactionDate(req.getTransactionDate());
        if (req.getNotes() != null)           expense.setNotes(req.getNotes());

        if (req.getCategoryId() != null) {
            Category cat = categoryRepository.findById(req.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
            expense.setCategory(cat);
            expense.setAiCategorized(false);
        }

        Expense saved = expenseRepository.save(expense);
        indexingService.indexExpense(saved);  // re-index with updated data
        return toResponse(saved);
    }

    public void delete(Long userId, Long expenseId) {
        Expense expense = expenseRepository.findById(expenseId)
                .filter(e -> e.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found"));
        expenseRepository.delete(expense);
    }

    // ── AI Helpers ────────────────────────────────────────────────────────────

    private void aiCategorize(Expense expense) {
        AiDTOs.CategorizationResult result = categorizationService.categorize(
                expense.getDescription(), expense.getMerchant());

        if (result.getCategoryId() != null) {
            categoryRepository.findById(result.getCategoryId())
                    .ifPresent(expense::setCategory);
        }

        expense.setAiCategorized(true);
        expense.setAiConfidence(BigDecimal.valueOf(result.getConfidence()));
    }

    // ── Mapper ────────────────────────────────────────────────────────────────

    public ExpenseDTOs.Response toResponse(Expense e) {
        ExpenseDTOs.CategoryDTO catDto = null;
        if (e.getCategory() != null) {
            catDto = ExpenseDTOs.CategoryDTO.builder()
                    .id(e.getCategory().getId())
                    .name(e.getCategory().getName())
                    .icon(e.getCategory().getIcon())
                    .color(e.getCategory().getColor())
                    .build();
        }

        return ExpenseDTOs.Response.builder()
                .id(e.getId())
                .amount(e.getAmount())
                .currency(e.getCurrency())
                .description(e.getDescription())
                .merchant(e.getMerchant())
                .transactionDate(e.getTransactionDate())
                .category(catDto)
                .aiCategorized(e.isAiCategorized())
                .aiConfidence(e.getAiConfidence())
                .source(e.getSource().name())
                .tags(e.getTags() != null ? List.of(e.getTags()) : List.of())
                .notes(e.getNotes())
                .build();
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
    }
}
