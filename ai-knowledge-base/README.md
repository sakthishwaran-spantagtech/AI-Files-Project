# AI Knowledge Base · Local TinyLlama Assistant

A full-stack application that turns a folder of plain `.txt` files into a private AI assistant. The backend reads your local knowledge files, picks the relevant ones for each question, and sends a context-grounded prompt to **TinyLlama running locally via Ollama**. No cloud, no telemetry, no vector database.

```
React (Vite, Axios)  ──►  Spring Boot 3 / Java 21  ──►  Ollama (localhost:11434)  ──►  TinyLlama
                                  │
                                  └──►  /data/knowledge/*.txt   (Java NIO)
```

---

## Tech Stack

| Layer    | Tech                                                            |
|----------|-----------------------------------------------------------------|
| Backend  | Java 21, Spring Boot 3.3, Spring WebFlux WebClient, Lombok, Maven |
| AI       | Ollama + **tinyllama** model                                    |
| Storage  | Local `.txt` files, Java NIO                                    |
| Frontend | React 18, Vite, React Router, Axios                             |
| Design   | Fraunces + Inter + JetBrains Mono, editorial paper aesthetic    |

---

## Prerequisites

- **Java 21+** (`java -version`)
- **Maven 3.9+** (`mvn -v`)
- **Node 18+** and **npm 9+** (`node -v`, `npm -v`)
- **Ollama** installed locally — https://ollama.com/download

---

## 1. Ollama + TinyLlama setup

Install Ollama (one-time):

```bash
# macOS
brew install ollama

# Linux
curl -fsSL https://ollama.com/install.sh | sh

# Windows: download from https://ollama.com/download
```

Start the Ollama daemon (in its own terminal, leave it running):

```bash
ollama serve
```

> On macOS the Ollama app starts the daemon automatically when you open it.

Pull and run the TinyLlama model (this is the exact command the project is wired to):

```bash
ollama run tinyllama
```

The first run downloads the model (~640 MB) and drops you into a REPL — you can `Ctrl+D` out of the REPL once it works; the model stays available on `http://localhost:11434`.

**Verify Ollama is reachable:**

```bash
curl http://localhost:11434/api/tags
# should return JSON with "tinyllama" in the list
```

---

## 2. Run the backend

```bash
cd backend
mvn spring-boot:run
```

The backend starts on **http://localhost:8080**. On first start it creates `backend/data/knowledge/` if it doesn't exist (the repo already ships three sample files there: `laptop.txt`, `mobile.txt`, `accessories.txt`).

Sanity-check it:

```bash
curl http://localhost:8080/api/health
curl http://localhost:8080/api/files
```

### REST API reference

| Method | Path                          | Purpose                              |
|--------|-------------------------------|--------------------------------------|
| GET    | `/api/health`                 | Health + model info                  |
| GET    | `/api/files`                  | List all knowledge files             |
| GET    | `/api/files/{fileName}`       | Read a file's contents               |
| POST   | `/api/files`                  | Create a new file                    |
| PUT    | `/api/files/{fileName}/append`| Append content to a file             |
| DELETE | `/api/files/{fileName}`       | Delete a file                        |
| POST   | `/api/chat/ask`               | Ask a question (RAG → TinyLlama)     |

**Example: ask a question**

```bash
curl -X POST http://localhost:8080/api/chat/ask \
  -H "Content-Type: application/json" \
  -d '{"question": "What is the price of the MacBook Pro 14 inch?"}'
```

**Example: create a new file**

```bash
curl -X POST http://localhost:8080/api/files \
  -H "Content-Type: application/json" \
  -d '{"fileName": "tablets", "content": "iPad Air M2 - price 59900 INR"}'
```

---

## 3. Run the frontend

```bash
cd frontend
npm install
npm run dev
```

The UI starts on **http://localhost:3000** and is preconfigured to call the Spring Boot backend on port 8080.

You should now have:

- A **Chat** page (ChatGPT-style) where you can scope a question to one file or query the whole knowledge base.
- A **Knowledge Base** page that lists every file with size and modified date.
- **New File / Add Content / View File** pages for CRUD on `.txt` sources.

---

## Project layout

```
ai-knowledge-base/
├── backend/
│   ├── pom.xml
│   ├── data/knowledge/                    # your .txt knowledge sources
│   │   ├── laptop.txt
│   │   ├── mobile.txt
│   │   └── accessories.txt
│   └── src/main/
│       ├── resources/application.yml
│       └── java/com/aikb/
│           ├── AiKnowledgeBaseApplication.java
│           ├── config/      OllamaProperties, KnowledgeProperties,
│           │                WebClientConfig, CorsConfig
│           ├── controller/  ChatController, FileController, HealthController
│           ├── dto/         Request / response / Ollama / ApiResponse classes
│           ├── exception/   Custom exceptions + GlobalExceptionHandler
│           ├── repository/  KnowledgeFileRepository  (Java NIO)
│           ├── service/     OllamaService, RagService, KnowledgeService,
│           │                PromptBuilder
│           └── util/        TextRelevanceScorer, FileNameValidator
└── frontend/
    ├── package.json
    ├── vite.config.js
    ├── index.html
    └── src/
        ├── main.jsx
        ├── App.jsx
        ├── services/api.js                # Axios client
        ├── styles/global.css              # Editorial design system
        ├── components/                    # Sidebar, Spinner, Alert
        └── pages/                         # Chat / Files / Create / Append / View
```

---

## How it works

### TinyLlama integration

`OllamaService` builds a JSON payload of the form

```json
{
  "model": "tinyllama",
  "prompt": "...",
  "stream": false,
  "options": { "temperature": 0.2, "num_predict": 512 }
}
```

and POSTs it to `http://localhost:11434/api/generate` using a Spring `WebClient`. The model name `tinyllama` is taken straight from `application.yml` and matches the model you ran with `ollama run tinyllama`. The response field `response` carries the generated text, which is trimmed and returned.

### Text file storage

`KnowledgeFileRepository` is the **only** class that touches disk. It uses `java.nio.file.Files` end-to-end:

- `Files.list` to enumerate `.txt` files
- `Files.readString` to load contents (UTF-8)
- `Files.writeString` with `CREATE_NEW` for creating new files
- `Files.writeString` with `APPEND` for appending (each append is prefixed with a newline so existing content is preserved)
- `Files.delete` for removal

Every file name passes through `FileNameValidator.normalize()`, which blocks path-traversal characters (`..`, `/`, `\`) and enforces the `.txt` extension.

### AI response generation (RAG without a vector DB)

`RagService.answer()` performs five steps:

1. **Tokenize** the user's question — lowercase, split on non-alphanumerics, drop English stop words.
2. **Score** every `.txt` file by counting how many query tokens appear in it (`TextRelevanceScorer`).
3. **Select the top-3** files. If the user pinned a specific file via the dropdown, only that file is used. If no file matches any keyword, the first three files are sent as a fallback.
4. **Build the context** by concatenating the chosen files with `=== Source: filename ===` headers, then trim to `knowledge.max-context-chars` (default 4000) so TinyLlama's small context window isn't blown.
5. **Prompt** TinyLlama with a strict instruction template (see `PromptBuilder`):

   > Answer the user's question using ONLY the information in the CONTEXT below. Do not use any outside knowledge. If the answer cannot be found in the CONTEXT, reply with exactly this sentence: **"Information not available in knowledge base."**

The response, the matched source filenames, and the generation time (ms) are bundled into an `AnswerResponse` and returned.

### Full request/response flow

```
1. User types a question in the React Chat page
   └─► axios POST /api/chat/ask  { question, fileName? }
2. ChatController validates the request
3. RagService:
     a. tokenize question
     b. score and load top-K .txt files via KnowledgeFileRepository (Java NIO)
     c. build strict prompt with PromptBuilder
4. OllamaService POSTs the prompt to http://localhost:11434/api/generate
5. TinyLlama returns the generated text
6. RagService wraps it in AnswerResponse(question, answer, sources, generationTimeMs)
7. GlobalExceptionHandler converts any failure to a clean ApiResponse(false, message)
8. React renders the assistant message with source pills + a timing badge
```

---

## Configuration

All knobs live in `backend/src/main/resources/application.yml`:

```yaml
ollama:
  base-url: http://localhost:11434
  model: tinyllama            # ← keep in sync with `ollama run tinyllama`
  endpoint: /api/generate
  timeout-seconds: 120
  temperature: 0.2
  num-predict: 512

knowledge:
  base-path: ./data/knowledge
  file-extension: .txt
  max-context-chars: 4000     # trim context fed to TinyLlama

cors:
  allowed-origins: http://localhost:3000,http://localhost:5173
```

Override the API base in the frontend by creating `frontend/.env.local`:

```
VITE_API_BASE=http://localhost:8080/api
```

---

## Troubleshooting

| Symptom | Likely cause / fix |
|---|---|
| `Unable to reach Ollama at http://localhost:11434` | Ollama daemon isn't running. Run `ollama serve` (or open the Ollama app). |
| Backend starts but `/api/chat/ask` returns 503 | The `tinyllama` model isn't pulled. Run `ollama run tinyllama` once. |
| TinyLlama answers from outside knowledge | Lower `ollama.temperature` in `application.yml` (try `0.0`) — TinyLlama is small and will still occasionally drift. |
| Answer is cut off | Raise `ollama.num-predict` (e.g. `1024`). |
| CORS error in browser | Add your frontend origin to `cors.allowed-origins` in `application.yml`. |
| 400 "File name must only contain letters…" | File names allow only `[a-zA-Z0-9_-]` plus the auto-added `.txt`. |
| Backend can't find files | Confirm working directory. `knowledge.base-path` is relative; the Maven plugin runs from the `backend/` folder. |

---

## Tips for better answers

TinyLlama is a 1.1 B-parameter model. To get the most out of it:

- Keep each `.txt` file focused on one topic.
- Use short factual statements ("Price: 165000 INR") rather than long marketing prose.
- Pin a single file via the Chat page's "Scope" dropdown when you know which file holds the answer — accuracy goes up sharply.
- Ask one specific question at a time.

---

## Build for production

```bash
# Backend executable jar
cd backend
mvn clean package
java -jar target/ai-knowledge-base-1.0.0.jar

# Frontend static bundle
cd ../frontend
npm run build
# output in frontend/dist/ — serve with any static server
```

---

## License

MIT — use freely.
