package com.aikb.service;

import com.aikb.config.OllamaProperties;
import com.aikb.dto.OllamaRequest;
import com.aikb.dto.OllamaResponse;
import com.aikb.exception.OllamaServiceException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Talks to the locally running Ollama daemon and sends prompts to the TinyLlama model.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OllamaService {

    private final WebClient ollamaWebClient;
    private final OllamaProperties properties;

    /**
     * Send a complete prompt (system rules + retrieved context + user question)
     * to TinyLlama through Ollama's /api/generate endpoint.
     */
    public String generate(String prompt) {
        Map<String, Object> options = new HashMap<>();
        options.put("temperature", properties.getTemperature());
        options.put("num_predict", properties.getNumPredict());

        OllamaRequest request = OllamaRequest.builder()
                .model(properties.getModel())
                .prompt(prompt)
                .stream(false)            // we want a single full response
                .options(options)
                .build();

        log.debug("Sending prompt to Ollama (model={}, promptLen={})",
                properties.getModel(), prompt.length());

        try {
            OllamaResponse response = ollamaWebClient.post()
                    .uri(properties.getEndpoint())
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(request)
                    .retrieve()
                    .onStatus(s -> s.is4xxClientError() || s.is5xxServerError(), r ->
                            r.bodyToMono(String.class).flatMap(body -> Mono.error(
                                    new OllamaServiceException(
                                            "Ollama returned status " + r.statusCode() + ": " + body))))
                    .bodyToMono(OllamaResponse.class)
                    .timeout(Duration.ofSeconds(properties.getTimeoutSeconds()))
                    .block();

            if (response == null || response.getResponse() == null) {
                throw new OllamaServiceException("Empty response from Ollama");
            }
            String answer = response.getResponse().trim();
            log.debug("Received response from Ollama ({} chars)", answer.length());
            return answer;

        } catch (WebClientResponseException e) {
            log.error("Ollama HTTP error: {} - {}", e.getStatusCode(), e.getResponseBodyAsString());
            throw new OllamaServiceException(
                    "Ollama request failed: " + e.getStatusCode() + " - " + e.getMessage(), e);
        } catch (OllamaServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("Unexpected error calling Ollama", e);
            throw new OllamaServiceException(
                    "Unable to reach Ollama at " + properties.getBaseUrl()
                  + ". Make sure 'ollama run tinyllama' is running.", e);
        }
    }
}
