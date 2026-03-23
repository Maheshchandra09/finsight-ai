package com.finsight.service;

import com.finsight.model.Expense;
import com.finsight.model.dto.AiDTOs;
import com.finsight.model.dto.ExpenseDTOs;
import com.finsight.repository.ExpenseRepository;
import com.finsight.service.ai.FinanceAssistant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReportService {

    private final ExpenseRepository expenseRepository;
    private final ExpenseService expenseService;
    private final FinanceAssistant financeAssistant;

    /**
     * Monthly report: totals, spend by category, top expenses, AI insight.
     * Cached in Redis — key includes userId + year + month.
     */
    @Cacheable(value = "monthly-reports", key = "#userId + '-' + #year + '-' + #month")
    @Transactional(readOnly = true)
    public AiDTOs.MonthlyReport getMonthlyReport(Long userId, int year, int month) {
        List<Expense> expenses = expenseRepository.findByUserAndMonth(userId, month, year);

        BigDecimal totalSpend = expenses.stream()
                .filter(e -> e.getAmount().compareTo(BigDecimal.ZERO) > 0)
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalIncome = expenses.stream()
                .filter(e -> e.getAmount().compareTo(BigDecimal.ZERO) < 0)
                .map(e -> e.getAmount().negate())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Spend by category — sorted descending
        Map<String, BigDecimal> spendByCategory = expenses.stream()
                .filter(e -> e.getCategory() != null && e.getAmount().compareTo(BigDecimal.ZERO) > 0)
                .collect(Collectors.groupingBy(
                        e -> e.getCategory().getName(),
                        Collectors.reducing(BigDecimal.ZERO, Expense::getAmount, BigDecimal::add)
                ))
                .entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .collect(Collectors.toMap(
                        Map.Entry::getKey, Map.Entry::getValue,
                        (a, b) -> a, LinkedHashMap::new
                ));

        // Top 5 expenses
        List<ExpenseDTOs.Response> topExpenses = expenses.stream()
                .sorted((a, b) -> b.getAmount().compareTo(a.getAmount()))
                .limit(5)
                .map(expenseService::toResponse)
                .toList();

        // AI-generated insight
        String insight = financeAssistant.generateMonthlyInsight(
                buildMonthlySummaryForAI(year, month, totalSpend, spendByCategory));

        return AiDTOs.MonthlyReport.builder()
                .year(year)
                .month(month)
                .totalSpend(totalSpend)
                .totalIncome(totalIncome)
                .netSavings(totalIncome.subtract(totalSpend))
                .spendByCategory(spendByCategory)
                .topExpenses(topExpenses)
                .aiInsight(insight)
                .build();
    }

    /**
     * Savings prediction based on last 3 months of data.
     * Cached in Redis for 1 hour to avoid repeated LLM calls.
     */
    @Cacheable(value = "savings-predictions", key = "#userId")
    @Transactional(readOnly = true)
    public AiDTOs.SavingsPrediction predictSavings(Long userId) {
        LocalDate threeMonthsAgo = LocalDate.now().minusMonths(3);
        List<Expense> recent = expenseRepository.findRecentExpenses(userId, threeMonthsAgo);

        if (recent.isEmpty()) {
            return AiDTOs.SavingsPrediction.builder()
                    .predictedSavingsNextMonth(BigDecimal.ZERO)
                    .averageMonthlySpend(BigDecimal.ZERO)
                    .recommendation("Add some expenses to get predictions!")
                    .confidenceScore(0.0)
                    .build();
        }

        BigDecimal totalSpend = recent.stream()
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal avgMonthlySpend = totalSpend.divide(BigDecimal.valueOf(3), 2, RoundingMode.HALF_UP);

        // Build summary for AI recommendation
        Map<String, BigDecimal> categoryTotals = recent.stream()
                .filter(e -> e.getCategory() != null)
                .collect(Collectors.groupingBy(
                        e -> e.getCategory().getName(),
                        Collectors.reducing(BigDecimal.ZERO, Expense::getAmount, BigDecimal::add)
                ));

        String summaryForAi = String.format(
                "Last 3 months total spend: ₹%s. Monthly average: ₹%s. " +
                "Category breakdown: %s. Number of transactions: %d.",
                totalSpend.toPlainString(),
                avgMonthlySpend.toPlainString(),
                categoryTotals,
                recent.size()
        );

        String recommendation = financeAssistant.generateMonthlyInsight(summaryForAi);

        // Simple heuristic prediction (can be replaced with actual ML model)
        BigDecimal predictedSavings = avgMonthlySpend
                .multiply(BigDecimal.valueOf(0.15))  // assume 15% savings potential
                .setScale(2, RoundingMode.HALF_UP);

        return AiDTOs.SavingsPrediction.builder()
                .predictedSavingsNextMonth(predictedSavings)
                .averageMonthlySpend(avgMonthlySpend)
                .recommendation(recommendation)
                .confidenceScore(0.72)
                .build();
    }

    // ── Private ────────────────────────────────────────────────────────────────

    private String buildMonthlySummaryForAI(int year, int month,
                                             BigDecimal totalSpend,
                                             Map<String, BigDecimal> byCategory) {
        return String.format(
                "Month: %d/%d. Total spend: ₹%s. " +
                "Breakdown by category: %s.",
                month, year,
                totalSpend.toPlainString(),
                byCategory
        );
    }
}
