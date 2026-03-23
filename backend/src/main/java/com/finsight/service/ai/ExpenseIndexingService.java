package com.finsight.service.ai;

import com.finsight.model.Expense;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Handles indexing expenses into the vector store for RAG retrieval.
 *
 * Each expense is serialized to a natural-language text segment so the
 * embedding model can create a meaningful semantic vector from it.
 *
 * e.g. "₹450 spent on Swiggy for dinner on 2024-03-15. Category: Food & Dining."
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ExpenseIndexingService {

    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;

    /**
     * Index a single expense asynchronously after creation/update.
     */
    @Async
    public void indexExpense(Expense expense) {
        try {
            String text = buildExpenseText(expense);

            Metadata metadata = Metadata.from(
                    "expense_id", expense.getId().toString()
            );
            metadata.put("user_id",  expense.getUser().getId().toString());
            metadata.put("date",     expense.getTransactionDate().toString());
            metadata.put("amount",   expense.getAmount().toPlainString());
            metadata.put("category", expense.getCategory() != null
                    ? expense.getCategory().getName() : "Uncategorized");

            TextSegment segment = TextSegment.from(text, metadata);
            Embedding embedding = embeddingModel.embed(segment).content();

            String id = embeddingStore.add(embedding, segment);
            log.debug("Indexed expense {} → embedding {}", expense.getId(), id);

        } catch (Exception e) {
            log.error("Failed to index expense {}: {}", expense.getId(), e.getMessage());
        }
    }

    /**
     * Bulk index — used on startup or CSV import.
     */
    @Async
    public void indexAll(List<Expense> expenses) {
        log.info("Bulk indexing {} expenses", expenses.size());
        expenses.forEach(this::indexExpense);
    }

    // ── Private ────────────────────────────────────────────────────────────────

    /**
     * Converts expense to natural language for embedding.
     * Rich text = better semantic search quality.
     */
    private String buildExpenseText(Expense expense) {
        StringBuilder sb = new StringBuilder();

        sb.append("₹").append(expense.getAmount())
          .append(" spent");

        if (expense.getMerchant() != null && !expense.getMerchant().isBlank()) {
            sb.append(" at ").append(expense.getMerchant());
        }

        sb.append(" for ").append(expense.getDescription());
        sb.append(" on ").append(expense.getTransactionDate());

        if (expense.getCategory() != null) {
            sb.append(". Category: ").append(expense.getCategory().getName());
        }

        if (expense.getTags() != null && expense.getTags().length > 0) {
            sb.append(". Tags: ").append(String.join(", ", expense.getTags()));
        }

        return sb.toString();
    }
}
