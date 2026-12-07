# AI-Powered IT Helpdesk

Java 17 · Spring Boot 3.5 · Spring AI 1.1 · MongoDB (Atlas Local, vector search) · Ollama (local LLM)

Employees chat with an AI assistant that
1. answers from your **knowledge base** (RAG over MongoDB vectors),
2. **creates tickets and checks ticket status** through tool calling,
3. **auto-triages** every new ticket (category, priority, group, suggested steps) via structured output,
4. remembers the conversation (per-user chat memory).

Everything runs locally, so no data leaves your machine.

## 1. Prerequisites
- JDK 17+ (IntelliJ can download one: File > Project Structure > SDK)
- Docker Desktop (for MongoDB + Ollama)
- About 16 GB RAM for `llama3.1:8b` (a GPU helps a lot but is optional)

## 2. Start the infrastructure
```bash
docker compose up -d
docker logs -f helpdesk-ollama-init     # wait for "models ready" (first pull is a few GB)
```
This starts MongoDB Atlas Local (port 27017), Ollama (port 11434) and pulls `llama3.1:8b` and `nomic-embed-text`.

## 3. Open in IntelliJ IDEA
1. **File > Open** and select the `helpdesk-ai` folder (the one containing `pom.xml`), then choose *Open as Project*.
2. Wait for Maven to import. Set the Project SDK to Java 17+ if prompted.
3. Run `HelpdeskApplication` (the green arrow next to `main`).
4. On first start the app seeds the sample knowledge base (`src/main/resources/kb-seed`).

Or from a terminal: `mvn spring-boot:run`

## 4. Try it
- **Browser:** http://localhost:8080 and sign in as `john@acme.com` / `password`
- **IntelliJ HTTP Client:** open `requests.http` and click the run icons
- **curl:**
```bash
curl -u john@acme.com:password -H 'Content-Type: application/json' \
  -d '{"message":"My VPN says authentication failed","conversationId":"demo-1"}' \
  http://localhost:8080/api/chat
```

### Demo users (all use password `password`, change before real use)
| User | Role | Can do |
|---|---|---|
| john@acme.com, jane@acme.com | USER | chat, create/view own tickets |
| agent@acme.com | AGENT | + list all tickets, change status |
| admin@acme.com | ADMIN | + manage knowledge base, actuator |

### Endpoints
| Method | Path | Role |
|---|---|---|
| POST | /api/chat | any user |
| POST | /api/chat/stream (SSE) | any user. Send your own `conversationId` |
| POST | /api/tickets | any user (requester = logged-in user) |
| GET | /api/tickets/mine, /api/tickets/{id} | owner or staff |
| GET | /api/tickets?status=&page=&size= | AGENT, ADMIN |
| PATCH | /api/tickets/{id}/status | AGENT, ADMIN |
| POST | /api/kb | ADMIN |
| GET | /api/kb/search?q= | ADMIN |

## 5. Expected behaviour (acceptance checklist)
- [ ] "My VPN says authentication failed" gets numbered steps taken from the VPN article.
- [ ] "That didn't work, please raise a ticket" returns a ticket id.
- [ ] `GET /api/tickets/mine` shows the ticket moving **NEW to TRIAGED** within seconds/minutes (CPU inference is slow).
- [ ] Asking about another user's ticket id returns "Ticket not found for this user."
- [ ] `GET /api/kb/search?q=cannot connect to vpn` returns VPN chunks.

## 6. Architecture in one picture
```
Browser / REST --> ChatController --> ChatService --> ChatClient
                                                      |- MessageChatMemoryAdvisor  (conversation memory)
                                                      |- QuestionAnswerAdvisor     (vector search in MongoDB)
                                                      |- Tools: createTicket / getTicketStatus
TicketService --(TicketCreatedEvent)--> TriageListener (@Async) --> TriageService --> Ollama
KnowledgeIngestionService --> TokenTextSplitter --> embeddings (Ollama) --> MongoDB kb_vectors
```
Key rules baked in:
- **Identity never comes from the model.** Tools read the user from `ToolContext`, set server-side from the authenticated principal, and re-check ownership.
- **AI never blocks the workflow.** Triage is async; any failure sets `NEEDS_MANUAL_TRIAGE`.
- **Memory is scoped per user** (`email::conversationId`), so guessing an id exposes nothing.

## 7. Troubleshooting
| Symptom | Fix |
|---|---|
| App fails at startup connecting to Ollama | `docker ps` shows `helpdesk-ollama`? Models pulled (`docker exec helpdesk-ollama ollama list`)? |
| KB search returns nothing right after first start | Atlas builds the vector index asynchronously. Wait 10-30 seconds. Check the app log for "KB seeded". |
| Changed the embedding model | Dimensions must match. Drop the `kb_vectors` collection and restart so the index is rebuilt and the KB re-seeded. |
| Tool calls never happen | The model must support tool calling (`llama3.1:8b`, `qwen2.5:7b`). Keep temperature low. |
| Triage JSON errors | The service retries once. If a model keeps failing, try `qwen2.5:7b` or lower `temperature`. |
| Slow answers | CPU inference is slow. Use a GPU, a smaller quantized model, or lower `num-ctx` in `application.yml`. |
| 401 in browser after login change | Close the tab/clear site credentials. Basic auth caches them. |

## 8. Before production
- Replace the in-memory Basic-auth users with OIDC/JWT (`spring-boot-starter-oauth2-resource-server`).
- Persist chat memory (the default is in-memory and resets on restart): implement `ChatMemoryRepository` over a Mongo collection.
- Add an audit collection (prompt, retrieved doc ids, tool calls, answer) and Micrometer dashboards.
- Build an evaluation set (30-50 questions with expected articles and triage labels) and run it in CI.
- **Version note:** Spring Boot 3.5 and Spring AI 1.x reached open-source end of life on 30 June 2026. This project pins Spring AI 1.1.6 (includes the May 2026 security fixes). Plan a move to Boot 4 + Spring AI 2.x (see the Spring AI upgrade notes).
