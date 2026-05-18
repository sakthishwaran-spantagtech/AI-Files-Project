package com.aikb.service;

import org.springframework.stereotype.Component;

@Component
public class PromptBuilder {

    private static final String FALLBACK = "Information not available in knowledge base.";

    /**
     * Builds a strict, context-grounded prompt for TinyLlama.
     * The model is instructed to use ONLY the provided context and to fall back
     * to a fixed message when the answer cannot be derived.
     */
    public String buildPrompt(String context, String question) {
        return """
                You are a strict knowledge base assistant.
                Answer the user's question using ONLY the information in the CONTEXT below.
                Do not use any outside knowledge.
                Do not invent facts.
                If the answer cannot be found in the CONTEXT, reply with exactly this sentence and nothing else:
                "%s"
                Keep the answer short, clear, and factual.

                CONTEXT:
                %s

                QUESTION:
                %s

                ANSWER:
                """.formatted(FALLBACK, context, question);
    }

    public String fallback() {
        return FALLBACK;
    }
}
