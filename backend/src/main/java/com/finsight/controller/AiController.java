package com.finsight.controller;

import com.finsight.model.dto.AiDTOs;
import com.finsight.service.AiQueryService;
import com.finsight.service.ReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/**
 * AI endpoints — the core differentiator of FinSight.
 *
 * POST /api/v1/users/{userId}/ai/query       → Natural language RAG query
 * GET  /api/v1/users/{userId}/ai/report      → Monthly report with AI insight
 * GET  /api/v1/users/{userId}/ai/predict     → Savings prediction
 */
@RestController
@RequestMapping("/api/v1/users/{userId}/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiQueryService aiQueryService;
    private final ReportService reportService;

    /**
     * Natural language query over expense history.
     *
     * Example request:
     * {
     *   "query": "How much did I spend on food last month?"
     * }
     *
     * Flow: query → embed → vector search → retrieve relevant expenses →
     *       inject as context → LLM → natural language answer
     */
    @PostMapping("/query")
    public ResponseEntity<AiDTOs.QueryResponse> query(
            @PathVariable Long userId,
            @Valid @RequestBody AiDTOs.QueryRequest request) {

        return ResponseEntity.ok(aiQueryService.query(userId, request.getQuery()));
    }

    /**
     * Monthly expense report with AI-generated insights.
     * Defaults to current month if not specified.
     */
    @GetMapping("/report")
    public ResponseEntity<AiDTOs.MonthlyReport> monthlyReport(
            @PathVariable Long userId,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {

        int reportYear  = year  != null ? year  : LocalDate.now().getYear();
        int reportMonth = month != null ? month : LocalDate.now().getMonthValue();

        return ResponseEntity.ok(reportService.getMonthlyReport(userId, reportYear, reportMonth));
    }

    /**
     * Predict next month's savings based on 3-month spending trend.
     * Response is cached in Redis for 1 hour.
     */
    @GetMapping("/predict")
    public ResponseEntity<AiDTOs.SavingsPrediction> predictSavings(
            @PathVariable Long userId) {

        return ResponseEntity.ok(reportService.predictSavings(userId));
    }
}
