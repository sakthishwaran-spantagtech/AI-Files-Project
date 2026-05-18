package com.aikb.service;

import com.aikb.config.KnowledgeProperties;
import com.aikb.dto.AnswerResponse;
import com.aikb.dto.FileInfo;
import com.aikb.dto.QuestionRequest;
import com.aikb.repository.KnowledgeFileRepository;
import com.aikb.util.TextRelevanceScorer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Lightweight RAG-style flow without a vector DB:
 *   1. tokenize the user question
 *   2. score each knowledge .txt file by keyword overlap
 *   3. take the most relevant file(s) and trim to a context window
 *   4. feed that context + question to TinyLlama through OllamaService
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RagService {

    private final KnowledgeFileRepository repository;
    private final OllamaService ollamaService;
    private final PromptBuilder promptBuilder;
    private final KnowledgeProperties knowledgeProperties;

    /**
     * Number of top files (by score) whose contents are concatenated into the context.
     */
    private static final int TOP_K_FILES = 3;

    public AnswerResponse answer(QuestionRequest request) {
        long started = System.currentTimeMillis();
        String question = request.getQuestion().trim();
        log.info("Answering question: '{}'", question);

        // 1. Retrieve relevant content
        RetrievedContext retrieved = retrieveContext(question, request.getFileName());

        // 2. Empty knowledge base -> short-circuit
        if (retrieved.context.isBlank()) {
            log.info("No relevant content found for question");
            return AnswerResponse.builder()
                    .question(question)
                    .answer(promptBuilder.fallback())
                    .sources(retrieved.sources)
                    .generationTimeMs(System.currentTimeMillis() - started)
                    .build();
        }

        // 3. Build prompt and call TinyLlama
        String prompt = promptBuilder.buildPrompt(retrieved.context, question);
        String answer = ollamaService.generate(prompt);

        long elapsed = System.currentTimeMillis() - started;
        log.info("Answered in {} ms, sources={}", elapsed, retrieved.sources);

        return AnswerResponse.builder()
                .question(question)
                .answer(answer)
                .sources(retrieved.sources)
                .generationTimeMs(elapsed)
                .build();
    }

    private RetrievedContext retrieveContext(String question, String requestedFile) {
        // If user pinned a specific file, use only that one.
        if (requestedFile != null && !requestedFile.isBlank()) {
            String content = repository.readFile(requestedFile);
            return new RetrievedContext(
                    trim(content, knowledgeProperties.getMaxContextChars()),
                    List.of(requestedFile));
        }

        List<FileInfo> files = repository.listFiles();
        if (files.isEmpty()) {
            return new RetrievedContext("", List.of());
        }

        Set<String> queryTokens = TextRelevanceScorer.tokenize(question);

        // Score every file
        List<ScoredFile> scored = new ArrayList<>();
        for (FileInfo info : files) {
            String content = repository.readFile(info.getName());
            int score = TextRelevanceScorer.score(
                    queryTokens, TextRelevanceScorer.tokenize(content));
            if (score > 0) {
                scored.add(new ScoredFile(info.getName(), content, score));
            }
        }

        // Fallback: if nothing matched, take the first few files anyway so the model
        // can still try; the strict prompt will return the fallback message if needed.
        if (scored.isEmpty()) {
            log.debug("No keyword overlap - sending first {} files as fallback context", TOP_K_FILES);
            files.stream().limit(TOP_K_FILES).forEach(info ->
                    scored.add(new ScoredFile(info.getName(),
                            repository.readFile(info.getName()), 0)));
        } else {
            scored.sort(Comparator.comparingInt((ScoredFile s) -> s.score).reversed());
        }

        List<ScoredFile> top = scored.stream().limit(TOP_K_FILES).toList();
        StringBuilder ctx = new StringBuilder();
        List<String> sources = new ArrayList<>();
        for (ScoredFile sf : top) {
            ctx.append("=== Source: ").append(sf.name).append(" ===\n")
               .append(sf.content).append("\n\n");
            sources.add(sf.name);
        }

        return new RetrievedContext(
                trim(ctx.toString(), knowledgeProperties.getMaxContextChars()),
                sources);
    }

    private String trim(String text, int maxChars) {
        if (text.length() <= maxChars) return text;
        return text.substring(0, maxChars) + "\n... [content truncated]";
    }

    private record ScoredFile(String name, String content, int score) {}

    private record RetrievedContext(String context, List<String> sources) {}
}
