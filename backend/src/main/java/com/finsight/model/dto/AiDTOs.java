package com.finsight.model.dto;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public class AiDTOs {

    // ── Natural Language Query ────────────────────────────────────────────────

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class QueryRequest {
        private String query;   // e.g. "How much did I spend on food in March?"
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class QueryResponse {
        private String answer;
        private List<ExpenseDTOs.Response> relevantExpenses;
        private Integer tokensUsed;
        private Long latencyMs;
    }

    // ── Categorization ────────────────────────────────────────────────────────

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CategorizationResult {
        private String categoryName;
        private Long categoryId;
        private double confidence;
        private String reasoning;
    }

    // ── Reports ───────────────────────────────────────────────────────────────

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class MonthlyReport {
        private int year;
        private int month;
        private BigDecimal totalSpend;
        private BigDecimal totalIncome;
        private BigDecimal netSavings;
        private Map<String, BigDecimal> spendByCategory;
        private List<ExpenseDTOs.Response> topExpenses;
        private String aiInsight;   // LLM-generated insight for the month
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class SavingsPrediction {
        private BigDecimal predictedSavingsNextMonth;
        private BigDecimal averageMonthlySpend;
        private String recommendation;   // AI-generated savings tip
        private double confidenceScore;
    }
}
