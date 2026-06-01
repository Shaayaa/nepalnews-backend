package com.nepalnews.service;

import com.nepalnews.repository.ArticleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Service @RequiredArgsConstructor
public class DeduplicationService {

    private final ArticleRepository articleRepository;

    public String computeHash(String url, String title) {
        try {
            String input = (url + title).toLowerCase().trim();
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new RuntimeException("Hash computation failed", e);
        }
    }

    public boolean isDuplicate(String url, String title) {
        String hash = computeHash(url, title);
        return articleRepository.existsByArticleHash(hash);
    }
}
