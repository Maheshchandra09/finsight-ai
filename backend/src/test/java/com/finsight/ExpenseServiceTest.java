package com.finsight.service;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    @Mock ExpenseRepository expenseRepository;
    @Mock UserRepository userRepository;
    @Mock CategoryRepository categoryRepository;
    @Mock CategorizationService categorizationService;
    @Mock ExpenseIndexingService indexingService;

    @InjectMocks ExpenseService expenseService;

    private User testUser;
    private Category foodCategory;

    @BeforeEach
    void setup() {
        testUser = User.builder().id(1L).email("test@finsight.com").name("Test User").build();
        foodCategory = Category.builder().id(1L).name("Food & Dining").icon("utensils").build();
    }

    @Test
    @DisplayName("Create expense with manual category — should not call AI")
    void createExpense_withCategory_skipsAI() {
        ExpenseDTOs.CreateRequest req = ExpenseDTOs.CreateRequest.builder()
                .amount(new BigDecimal("450.00"))
                .description("Lunch at Swiggy")
                .transactionDate(LocalDate.now())
                .categoryId(1L)
                .build();

        Expense savedExpense = Expense.builder()
                .id(1L).user(testUser).amount(req.getAmount())
                .description(req.getDescription())
                .transactionDate(req.getTransactionDate())
                .category(foodCategory)
                .source(Expense.ExpenseSource.MANUAL)
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(foodCategory));
        when(expenseRepository.save(any())).thenReturn(savedExpense);

        ExpenseDTOs.Response response = expenseService.create(1L, req);

        assertThat(response.getAmount()).isEqualByComparingTo("450.00");
        assertThat(response.getCategory().getName()).isEqualTo("Food & Dining");
        assertThat(response.isAiCategorized()).isFalse();

        verify(categorizationService, never()).categorize(any(), any());
        verify(indexingService).indexExpense(any());
    }

    @Test
    @DisplayName("Create expense without category — should auto-categorize via AI")
    void createExpense_withoutCategory_callsAI() {
        ExpenseDTOs.CreateRequest req = ExpenseDTOs.CreateRequest.builder()
                .amount(new BigDecimal("320.00"))
                .description("Uber ride to airport")
                .transactionDate(LocalDate.now())
                .build();  // no categoryId

        AiDTOs.CategorizationResult aiResult = AiDTOs.CategorizationResult.builder()
                .categoryName("Transportation")
                .categoryId(2L)
                .confidence(0.95)
                .build();

        Category transportCat = Category.builder().id(2L).name("Transportation").build();

        Expense savedExpense = Expense.builder()
                .id(2L).user(testUser).amount(req.getAmount())
                .description(req.getDescription())
                .transactionDate(req.getTransactionDate())
                .category(transportCat)
                .aiCategorized(true)
                .aiConfidence(new BigDecimal("0.95"))
                .source(Expense.ExpenseSource.MANUAL)
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(categorizationService.categorize("Uber ride to airport", null)).thenReturn(aiResult);
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(transportCat));
        when(expenseRepository.save(any())).thenReturn(savedExpense);

        ExpenseDTOs.Response response = expenseService.create(1L, req);

        assertThat(response.isAiCategorized()).isTrue();
        assertThat(response.getCategory().getName()).isEqualTo("Transportation");

        verify(categorizationService).categorize("Uber ride to airport", null);
    }
}
