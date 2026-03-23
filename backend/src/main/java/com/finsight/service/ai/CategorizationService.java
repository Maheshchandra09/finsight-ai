package com.finsight.service.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finsight.model.dto.AiDTOs;
import com.finsight.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class CategorizationService {

    private final FinanceAssistant financeAssistant;
    private final CategoryRepository categoryRepository;
    private final ObjectMapper objectMapper;

    /**
     * Auto-categorize an expense using the LLM.
     * Returns a CategorizationResult with category name, id, and confidence.
     */
    public AiDTOs.CategorizationResult categorize(String description, String merchant) {
        String input = buildCategorizationInput(description, merchant);

        try {
            String json = financeAssistant.categorize(input);
            JsonNode node = objectMapper.readTree(sanitizeJson(json));

            String categoryName = node.get("category").asText();
            double confidence   = node.get("confidence").asDouble();
            String reasoning    = node.has("reasoning")
                    ? node.get("reasoning").asText() : "";

            Long categoryId = categoryRepository.findByName(categoryName)
                    .map(c -> c.getId())
                    .orElse(null);

            log.debug("Categorized '{}' → {} ({:.0f}%)", description, categoryName, confidence * 100);

            return AiDTOs.CategorizationResult.builder()
                    .categoryName(categoryName)
                    .categoryId(categoryId)
                    .confidence(confidence)
                    .reasoning(reasoning)
                    .build();

        } catch (Exception e) {
            log.warn("Categorization failed for '{}': {}", description, e.getMessage());
            return fallbackCategory();
        }
    }

    // ── Private ────────────────────────────────────────────────────────────────

    private String buildCategorizationInput(String description, String merchant) {
        if (merchant != null && !merchant.isBlank()) {
            return String.format("Description: %s | Merchant: %s", description, merchant);
        }
        return "Description: " + description;
    }

    /** Strip markdown fences if LLM wraps JSON in ```json ``` */
    private String sanitizeJson(String raw) {
        return raw.replaceAll("```json|```", "").trim();
    }

    private AiDTOs.CategorizationResult fallbackCategory() {
        return AiDTOs.CategorizationResult.builder()
                .categoryName("Other")
                .categoryId(categoryRepository.findByName("Other")
                        .map(c -> c.getId()).orElse(null))
                .confidence(0.0)
                .reasoning("Fallback due to categorization error")
                .build();
    }
}
