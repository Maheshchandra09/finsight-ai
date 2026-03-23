package com.finsight.config;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiEmbeddingModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import com.finsight.service.ai.FinanceAssistant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiConfig {

    @Value("${ai.openai.api-key}")
    private String openAiApiKey;

    @Value("${ai.openai.model}")
    private String chatModel;

    @Value("${ai.openai.temperature}")
    private double temperature;

    @Value("${ai.openai.max-tokens}")
    private int maxTokens;

    @Value("${ai.rag.max-results}")
    private int ragMaxResults;

    /**
     * Main chat LLM — OpenAI GPT-4o-mini.
     * Swap to AzureOpenAiChatModel or AnthropicChatModel with zero code changes.
     */
    @Bean
    public ChatLanguageModel chatLanguageModel() {
        return OpenAiChatModel.builder()
                .apiKey(openAiApiKey)
                .modelName(chatModel)
                .temperature(temperature)
                .maxTokens(maxTokens)
                .build();
    }

    /**
     * Embedding model.
     * Using local all-MiniLM-L6-v2 (no API cost) for embeddings.
     * Swap to OpenAiEmbeddingModel for higher quality in production.
     */
    @Bean
    public EmbeddingModel embeddingModel() {
        // Local model — no API key needed, runs on CPU
        return new AllMiniLmL6V2EmbeddingModel();
    }

    /**
     * In-memory vector store — perfect for MVP/portfolio demo.
     * Swap to PgVectorEmbeddingStore or PineconeEmbeddingStore for production.
     */
    @Bean
    public EmbeddingStore<TextSegment> embeddingStore() {
        return new InMemoryEmbeddingStore<>();
    }

    /**
     * RAG content retriever — wires embedding model + vector store.
     */
    @Bean
    public ContentRetriever contentRetriever(
            EmbeddingStore<TextSegment> embeddingStore,
            EmbeddingModel embeddingModel) {

        return EmbeddingStoreContentRetriever.builder()
                .embeddingStore(embeddingStore)
                .embeddingModel(embeddingModel)
                .maxResults(ragMaxResults)
                .minScore(0.6)   // ignore low-relevance segments
                .build();
    }

    /**
     * High-level AI assistant with RAG — the core LangChain4j "AI Service".
     * The interface is in service/ai/FinanceAssistant.java.
     */
    @Bean
    public FinanceAssistant financeAssistant(
            ChatLanguageModel chatLanguageModel,
            ContentRetriever contentRetriever) {

        return AiServices.builder(FinanceAssistant.class)
                .chatLanguageModel(chatLanguageModel)
                .contentRetriever(contentRetriever)
                .chatMemoryProvider(memoryId ->
                        MessageWindowChatMemory.withMaxMessages(20))
                .build();
    }
}
