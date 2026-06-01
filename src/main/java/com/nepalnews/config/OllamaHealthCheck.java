package com.nepalnews.config;

import com.nepalnews.service.OllamaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class OllamaHealthCheck implements ApplicationRunner {

    private final OllamaService ollamaService;

    @Override
    public void run(ApplicationArguments args) {
        log.info("Checking Ollama availability...");

        if (ollamaService.isAvailable()) {
            log.info("Ollama is AVAILABLE — AI summarization is active");
        } else {
            log.warn("══════════════════════════════════════════════════");
            log.warn("  Ollama is NOT running — AI summarization disabled");
            log.warn("  Articles will be saved WITHOUT AI summaries.");
            log.warn("  To enable AI: run 'ollama serve' in a terminal.");
            log.warn("  Then restart this app or wait — processing is");
            log.warn("  retried every 2 minutes automatically.");
            log.warn("══════════════════════════════════════════════════");
        }
    }
}