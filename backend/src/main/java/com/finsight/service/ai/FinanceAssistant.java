package com.finsight.service.ai;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;

/**
 * LangChain4j AI Service — declarative interface wired with RAG.
 *
 * LangChain4j automatically:
 *  1. Embeds the user query
 *  2. Retrieves relevant expense segments from the vector store (RAG)
 *  3. Injects them as context into the prompt
 *  4. Calls the LLM and returns the answer
 *
 * No boilerplate — just annotations.
 */
public interface FinanceAssistant {

    @SystemMessage("""
        You are FinSight, a smart personal finance assistant.
        You have access to the user's expense history through the provided context.
        
        Your job:
        - Answer questions about spending patterns, totals, comparisons accurately.
        - Reference specific expenses from the context when relevant.
        - Give practical, actionable financial insights.
        - Always mention amounts with the correct currency (default: INR ₹).
        - If the context doesn't contain enough data to answer, say so clearly.
        - Keep responses concise and structured. Use bullet points for lists.
        - Never make up expense data that isn't in the context.
        """)
    String chat(@MemoryId Long userId, @UserMessage String userQuery);

    /**
     * Categorize a single expense description.
     * Returns JSON: {"category": "Food & Dining", "confidence": 0.95, "reasoning": "..."}
     */
    @SystemMessage("""
        You are an expense categorization engine.
        Given an expense description and optional merchant name, output ONLY valid JSON:
        {
          "category": "<one of the system categories>",
          "confidence": <0.0 to 1.0>,
          "reasoning": "<one sentence>"
        }
        
        System categories: Food & Dining, Transportation, Shopping, Entertainment,
        Healthcare, Utilities, Housing, Education, Travel, Subscriptions, Income, Other.
        
        Rules:
        - UPI/wallet payments → infer from description
        - Swiggy/Zomato → Food & Dining
        - Ola/Uber → Transportation
        - Amazon/Flipkart → Shopping
        - Netflix/Spotify → Subscriptions
        - No markdown, no explanation, ONLY JSON.
        """)
    String categorize(@UserMessage String expenseDescription);

    /**
     * Generate a monthly savings insight.
     */
    @SystemMessage("""
        You are a financial advisor analyzing monthly expense data.
        Given expense summary data, provide:
        1. Key spending pattern observed
        2. One specific actionable savings tip
        3. Predicted savings for next month
        
        Be specific, concise, and realistic. Format as plain text, 3-4 sentences max.
        """)
    String generateMonthlyInsight(@UserMessage String monthlySummary);
}
