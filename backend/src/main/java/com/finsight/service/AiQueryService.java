package com.finsight.service;

import com.finsight.model.dto.AiDTOs;
import com.finsight.model.dto.ExpenseDTOs;
import com.finsight.repository.ExpenseRepository;
import com.finsight.service.ai.FinanceAssistant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiQueryService {

    private final FinanceAssistant financeAssistant;
    private final ExpenseRepository expenseRepository;
    private final ExpenseService expenseService;

    /**
     * Natural language query with full RAG pipeline.
     * e.g. "How much did I spend on food in March?"
     *      "What were my top 3 expenses last week?"
     *      "Compare my spending this month vs last month"
     */
    @Transactional(readOnly = true)
    public AiDTOs.QueryResponse query(Long userId, String userQuery) {
        long start = Instant.now().toEpochMilli();

        // RAG is handled transparently by LangChain4j AI Service.
        // The FinanceAssistant automatically retrieves relevant expense
        // segments from the vector store and injects them as context.
        String answer = financeAssistant.chat(userId, userQuery);

        long latency = Instant.now().toEpochMilli() - start;
        log.info("AI query for user {} completed in {}ms", userId, latency);

        return AiDTOs.QueryResponse.builder()
                .answer(answer)
                .latencyMs(latency)
                .build();
    }
}
