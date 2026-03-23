# FinSight AI 💰

> AI-powered personal finance backend — expense tracking with LLM-based auto-categorization and RAG-powered natural language querying.

[![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2-brightgreen?logo=spring)](https://spring.io/projects/spring-boot)
[![LangChain4j](https://img.shields.io/badge/LangChain4j-0.29-blue)](https://github.com/langchain4j/langchain4j)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-blue?logo=postgresql)](https://www.postgresql.org/)
[![Redis](https://img.shields.io/badge/Redis-7-red?logo=redis)](https://redis.io/)

---

## What It Does

FinSight AI is a backend system that lets users track expenses and ask questions about their spending in plain English — powered by a full **RAG (Retrieval-Augmented Generation)** pipeline.

| Feature | Description |
|---|---|
| **AI Auto-Categorization** | LLM classifies each expense into a category (Food, Travel, etc.) with a confidence score |
| **Natural Language Querying** | Ask "How much did I spend on food in March?" — RAG retrieves relevant expenses, LLM answers |
| **Monthly Reports** | Aggregated spend by category + LLM-generated financial insight |
| **Savings Prediction** | 3-month trend analysis + AI-generated savings recommendation, cached in Redis |
| **Vector Search** | Expenses are embedded and stored for semantic similarity retrieval |

---

## Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                        REST API Layer                        │
│         ExpenseController    AiController                    │
└────────────────────┬────────────────────┬───────────────────┘
                     │                    │
         ┌───────────▼────────┐  ┌────────▼──────────────────┐
         │   ExpenseService   │  │      AiQueryService        │
         │   ReportService    │  │   CategorizationService    │
         └───────────┬────────┘  └────────┬──────────────────┘
                     │                    │
         ┌───────────▼────────┐  ┌────────▼──────────────────┐
         │  JPA Repositories  │  │   LangChain4j AI Service  │
         │  (PostgreSQL)      │  │   (FinanceAssistant)       │
         └────────────────────┘  └────────┬──────────────────┘
                                          │
                          ┌───────────────┼──────────────────┐
                          │               │                  │
                  ┌───────▼──────┐ ┌──────▼──────┐  ┌───────▼──────┐
                  │  OpenAI LLM  │ │  Embedding  │  │ Vector Store │
                  │  (GPT-4o-mini│ │  Model      │  │ (In-Memory / │
                  │   via API)   │ │ (MiniLM-L6) │  │  pgvector)   │
                  └──────────────┘ └─────────────┘  └──────────────┘

Redis Cache: monthly-reports (1hr TTL), savings-predictions (1hr TTL)
```

### RAG Flow (Natural Language Query)

```
User Query → Embed Query → Vector Search → Top-K Expense Segments
    → Inject as Context → LLM → Natural Language Answer
```

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.2 |
| AI / LLM | LangChain4j 0.29 + OpenAI GPT-4o-mini |
| Embeddings | all-MiniLM-L6-v2 (local, no API cost) |
| Vector Store | In-Memory (swap to pgvector / Pinecone) |
| Database | PostgreSQL 16 |
| Caching | Redis 7 |
| Migrations | Flyway |
| Build | Maven |

---

## Getting Started

### Prerequisites
- Java 21
- Docker & Docker Compose
- OpenAI API key

### Run locally

```bash
# 1. Clone
git clone https://github.com/yourusername/finsight-ai
cd finsight-ai

# 2. Start PostgreSQL + Redis
docker-compose up -d

# 3. Set environment variables
export OPENAI_API_KEY=sk-...

# 4. Run
./mvnw spring-boot:run
```

API is live at `http://localhost:8080`

---

## API Reference

### Expenses

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/v1/users/{id}/expenses` | Create expense (AI auto-categorizes if no categoryId) |
| `GET` | `/api/v1/users/{id}/expenses` | List all expenses |
| `GET` | `/api/v1/users/{id}/expenses/{eid}` | Get by ID |
| `PUT` | `/api/v1/users/{id}/expenses/{eid}` | Update |
| `DELETE` | `/api/v1/users/{id}/expenses/{eid}` | Delete |

### AI Endpoints

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/v1/users/{id}/ai/query` | Natural language RAG query |
| `GET` | `/api/v1/users/{id}/ai/report` | Monthly report + AI insight |
| `GET` | `/api/v1/users/{id}/ai/predict` | Savings prediction (Redis cached) |

### Example: Natural Language Query

```bash
curl -X POST http://localhost:8080/api/v1/users/1/ai/query \
  -H "Content-Type: application/json" \
  -d '{"query": "How much did I spend on food last month?"}'
```

```json
{
  "answer": "You spent ₹4,250 on Food & Dining in February across 8 transactions. Your largest was ₹850 at Swiggy on Feb 14th. This is 23% of your total monthly spend.",
  "latencyMs": 1240
}
```

### Example: Create Expense (AI categorizes automatically)

```bash
curl -X POST http://localhost:8080/api/v1/users/1/expenses \
  -H "Content-Type: application/json" \
  -d '{
    "amount": 450.00,
    "description": "Swiggy dinner order",
    "merchant": "Swiggy",
    "transactionDate": "2025-03-15"
  }'
```

```json
{
  "id": 1,
  "amount": 450.00,
  "description": "Swiggy dinner order",
  "category": {
    "name": "Food & Dining",
    "icon": "utensils",
    "color": "#FF6B6B"
  },
  "aiCategorized": true,
  "aiConfidence": 0.97
}
```

---

## Key Design Decisions

**Why LangChain4j?**  
Java-native LLM framework with first-class Spring Boot integration. Declarative AI Services via annotations — zero boilerplate for RAG pipelines.

**Why in-memory vector store?**  
Perfect for portfolio/demo. Swap to `PgVectorEmbeddingStore` (PostgreSQL pgvector extension) or `PineconeEmbeddingStore` with a single config change — the service layer doesn't change.

**Why local embeddings?**  
all-MiniLM-L6-v2 runs on CPU with no API cost. Quality is sufficient for expense search. Swap to `OpenAiEmbeddingModel` for higher accuracy.

**Redis caching strategy**  
LLM calls are expensive (~500ms, $0.001/call). Monthly reports and predictions are cached with 1-hour TTL. Cache is evicted on new expense creation for that month.

---

## Roadmap

- [ ] JWT authentication + Spring Security
- [ ] CSV import for bank statements
- [ ] pgvector for persistent embeddings
- [ ] Budget alerts (event-driven with Spring Events)
- [ ] Multi-currency support with live exchange rates
- [ ] AWS deployment (EC2 + RDS + ElastiCache)

---

## License

MIT
