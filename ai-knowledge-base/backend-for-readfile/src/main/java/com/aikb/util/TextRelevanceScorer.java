package com.aikb.util;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Simple keyword-overlap scorer used as a lightweight RAG step.
 * No external vector DB - everything happens in-memory.
 */
public final class TextRelevanceScorer {

    private static final Set<String> STOP_WORDS = new HashSet<>(Arrays.asList(
            "a", "an", "the", "is", "are", "was", "were", "be", "been", "being",
            "of", "to", "in", "on", "at", "by", "for", "with", "about", "from",
            "and", "or", "but", "if", "then", "than", "so", "as", "that", "this",
            "these", "those", "it", "its", "i", "you", "he", "she", "they", "we",
            "me", "him", "her", "them", "us", "my", "your", "his", "their", "our",
            "what", "which", "who", "whom", "where", "when", "why", "how",
            "do", "does", "did", "can", "could", "would", "should", "will", "shall",
            "may", "might", "must", "have", "has", "had", "not", "no", "yes",
            "tell", "give", "show", "explain", "describe", "list", "want", "need",
            "please"
    ));

    private TextRelevanceScorer() {}

    /**
     * Tokenize text: lowercase, split on non-alphanumeric, drop stop words and tiny tokens.
     */
    public static Set<String> tokenize(String text) {
        if (text == null || text.isBlank()) {
            return Set.of();
        }
        Set<String> tokens = new HashSet<>();
        for (String raw : text.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
            if (raw.length() >= 3 && !STOP_WORDS.contains(raw)) {
                tokens.add(raw);
            }
        }
        return tokens;
    }

    /**
     * Score = number of query tokens that appear in the document tokens.
     */
    public static int score(Set<String> queryTokens, Set<String> docTokens) {
        if (queryTokens.isEmpty() || docTokens.isEmpty()) {
            return 0;
        }
        int overlap = 0;
        for (String token : queryTokens) {
            if (docTokens.contains(token)) {
                overlap++;
            }
        }
        return overlap;
    }
}
