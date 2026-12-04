package com.example.demo.services;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.models.RefreshToken;
import com.example.demo.repositories.RefreshTokenRepository;

@Service
public class RefreshTokenService {
    public static final Duration TOKEN_LIFETIME = Duration.ofDays(7);

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final RefreshTokenRepository repository;

    public RefreshTokenService(RefreshTokenRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public String create(String username) {
        byte[] randomBytes = new byte[32];
        SECURE_RANDOM.nextBytes(randomBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
        repository.save(new RefreshToken(hash(rawToken), username, Instant.now().plus(TOKEN_LIFETIME)));
        return rawToken;
    }

    @Transactional
    public Optional<RotatedToken> rotate(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return Optional.empty();
        }

        String tokenHash = hash(rawToken);
        Optional<RefreshToken> existing = repository.findByTokenHash(tokenHash);
        if (existing.isEmpty()) {
            return Optional.empty();
        }

        Instant now = Instant.now();
        if (repository.consumeActiveToken(tokenHash, now) != 1) {
            return Optional.empty();
        }

        String replacement = create(existing.get().getUsername());
        return Optional.of(new RotatedToken(existing.get().getUsername(), replacement));
    }

    @Transactional
    public void revoke(String rawToken) {
        if (rawToken != null && !rawToken.isBlank()) {
            repository.deleteByTokenHash(hash(rawToken));
        }
    }

    private String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("No se pudo proteger el refresh token", exception);
        }
    }

    public record RotatedToken(String username, String value) {
    }
}
