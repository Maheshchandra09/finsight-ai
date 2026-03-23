package com.finsight.model.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// ── Request DTOs ────────────────────────────────────────────────────────────

public class ExpenseDTOs {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CreateRequest {

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be positive")
        private BigDecimal amount;

        @Size(max = 3)
        private String currency = "INR";

        @NotBlank(message = "Description is required")
        @Size(max = 500)
        private String description;

        private String merchant;

        @NotNull(message = "Transaction date is required")
        private LocalDate transactionDate;

        private Long categoryId;   // optional — AI will auto-categorize if omitted

        private List<String> tags;
        private String notes;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class UpdateRequest {
        private BigDecimal amount;
        private String description;
        private String merchant;
        private LocalDate transactionDate;
        private Long categoryId;
        private List<String> tags;
        private String notes;
    }

    // ── Response DTO ──────────────────────────────────────────────────────────

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class Response {
        private Long id;
        private BigDecimal amount;
        private String currency;
        private String description;
        private String merchant;
        private LocalDate transactionDate;
        private CategoryDTO category;
        private boolean aiCategorized;
        private BigDecimal aiConfidence;
        private String source;
        private List<String> tags;
        private String notes;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CategoryDTO {
        private Long id;
        private String name;
        private String icon;
        private String color;
    }
}
