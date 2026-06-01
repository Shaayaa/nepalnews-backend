package com.nepalnews.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import java.time.Duration;
import java.util.*;
import org.springframework.boot.web.client.RestTemplateBuilder;

@Service
@Slf4j
public class OllamaService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${news.ai.ollama.base-url:http://localhost:11434}")
    private String ollamaBaseUrl;

    @Value("${news.ai.ollama.model:llama3.2:3b}")
    private String model;

    @Value("${news.ai.ollama.timeout:60}")
    private int timeoutSeconds;

    @Value("${news.ai.enabled:true}")
    private boolean aiEnabled;

    @Value("${news.ai.summarization.max-input-chars:1500}")
    private int maxInputChars;

    // Build RestTemplate with long timeout — local models can be slow
    public OllamaService(RestTemplateBuilder builder,
                         @Value("${news.ai.ollama.timeout:60}") int timeout) {
        this.restTemplate = builder
                .connectTimeout(Duration.ofSeconds(10))
                .readTimeout(Duration.ofSeconds(timeout))
                .build();
    }

    /**
     * Generates a 2–4 sentence English summary of an article.
     * Written for a Nepali-American audience in the US.
     */
    public String generateSummary(String title, String content, String language) {
        if (!aiEnabled || title == null || title.isBlank()) return null;

        String inputText = truncate(
                content != null ? content : title, maxInputChars);

        String prompt = buildSummaryPrompt(title, inputText, language);

        try {
            String response = callOllama(prompt, 250);
            if (response != null && !response.isBlank()) {
                return cleanResponse(response);
            }
        } catch (Exception e) {
            log.warn("AI summary failed for '{}': {}",
                    title.substring(0, Math.min(title.length(), 50)), e.getMessage());
        }
        return null;
    }

    /**
     * Generates a list of 3–5 lowercase topic tags for an article.
     */
    public List<String> generateTags(String title, String summary) {
        if (!aiEnabled || title == null || title.isBlank()) return List.of();

        String prompt = buildTagsPrompt(title, summary);

        try {
            String response = callOllama(prompt, 100);
            if (response != null && !response.isBlank()) {
                return parseTagsFromResponse(response);
            }
        } catch (Exception e) {
            log.warn("Tag generation failed for '{}': {}",
                    title.substring(0, Math.min(title.length(), 50)), e.getMessage());
        }
        return List.of();
    }

    public boolean isAvailable() {
        try {
            String url = ollamaBaseUrl + "/api/tags";
            ResponseEntity<String> resp =
                    restTemplate.getForEntity(url, String.class);
            return resp.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            log.warn("Ollama not available at {}: {}", ollamaBaseUrl, e.getMessage());
            return false;
        }
    }

    private String callOllama(String prompt, int maxTokens) throws Exception {
        String url = ollamaBaseUrl + "/api/generate";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = new HashMap<>();
        body.put("model", model);
        body.put("prompt", prompt);
        body.put("stream", false);
        body.put("options", Map.of(
                "num_predict", maxTokens,
                "temperature", 0.3,
                "top_p", 0.9
        ));

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

        ResponseEntity<String> response =
                restTemplate.postForEntity(url, request, String.class);

        if (!response.getStatusCode().is2xxSuccessful()
                || response.getBody() == null) {
            throw new RuntimeException("Ollama returned: " + response.getStatusCode());
        }

        JsonNode json = objectMapper.readTree(response.getBody());
        return json.path("response").asText(null);
    }

    private String buildSummaryPrompt(String title, String content, String language) {
        String langNote = "ne".equals(language)
                ? "The original article is in Nepali."
                : "The original article is in English.";

        return String.format(
                "You are a news summarizer for Nepali-Americans living in the United States.\n" +
                "%s\n\n" +
                "Write a summary in clear English in exactly 2 to 4 sentences.\n" +
                "Focus on: who, what, where, when, and why it matters.\n" +
                "Do NOT start with 'This article', 'The article', or 'In this article'.\n" +
                "Do NOT include your own opinions. Be factual and concise.\n" +
                "Output ONLY the summary sentences — no introduction, no labels.\n\n" +
                "Article title: %s\n\n" +
                "Article content: %s\n\n" +
                "Summary:",
                langNote, title, content
        );
    }

    private String buildTagsPrompt(String title, String summary) {
        return String.format(
                "Given this news headline and summary, output ONLY a JSON array of 3 to 5 " +
                "lowercase topic tags. No explanation. No extra text. Only the JSON array.\n" +
                "Example output: [\"nepal\",\"politics\",\"election\"]\n\n" +
                "Headline: %s\n" +
                "Summary: %s\n\n" +
                "Tags:",
                title,
                summary != null ? summary : title
        );
    }

    private List<String> parseTagsFromResponse(String response) {
        try {
            String cleaned = response.trim();
            int start = cleaned.indexOf('[');
            int end = cleaned.lastIndexOf(']');
            if (start == -1 || end == -1 || end <= start) return List.of();

            String jsonArray = cleaned.substring(start, end + 1);
            JsonNode arr = objectMapper.readTree(jsonArray);

            List<String> tags = new ArrayList<>();
            if (arr.isArray()) {
                arr.forEach(node -> {
                    String tag = node.asText().toLowerCase()
                            .replaceAll("[^a-z0-9-]", "").trim();
                    if (!tag.isEmpty() && tag.length() <= 50) {
                        tags.add(tag);
                    }
                });
            }
            return tags.subList(0, Math.min(tags.size(), Math.min(tags.size(), 5)));
        } catch (Exception e) {
            log.debug("Could not parse tags from: {}", response);
            return List.of();
        }
    }

    private String cleanResponse(String text) {
        if (text == null) return null;
        return text
                .replaceAll("^[\\\"']+", "")
                .replaceAll("[\\\"']+$", "")
                .replaceAll("^Summary:\\s*", "")
                .replaceAll("^Here is.*?\\:\\s*", "")
                .trim();
    }

    private String truncate(String text, int max) {
        if (text == null) return "";
        return text.length() <= max ? text : text.substring(0, max);
    }
}
