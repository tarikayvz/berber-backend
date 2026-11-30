package com.berberapp.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.berberapp.config.RefreshTokenProperties;

@Component
public class RefreshTokenGenerator {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final String HASH_ALGORITHM =
        "SHA-256";

    private static final int MIN_TOKEN_LENGTH = 43;

    private static final int MAX_TOKEN_LENGTH = 171;

    private static final Pattern TOKEN_PATTERN =
        Pattern.compile("[A-Za-z0-9_-]+");

    private static final Base64.Encoder TOKEN_ENCODER =
        Base64.getUrlEncoder().withoutPadding();

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final RefreshTokenProperties properties;

    private final SecureRandom secureRandom;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public RefreshTokenGenerator(
            RefreshTokenProperties properties) {

        this.properties = properties;
        this.secureRandom = new SecureRandom();
    }

    // ==========================================
    // TOKEN GENERATION
    // ==========================================

    public String generateToken() {

        byte[] randomBytes =
            new byte[properties.getTokenBytes()];

        secureRandom.nextBytes(randomBytes);

        return TOKEN_ENCODER.encodeToString(
            randomBytes
        );
    }

    // ==========================================
    // TOKEN HASHING
    // ==========================================

    public String hashToken(String rawToken) {

        if (!isValidTokenFormat(rawToken)) {

            throw new IllegalArgumentException(
                "Invalid refresh token format"
            );
        }

        try {

            MessageDigest messageDigest =
                MessageDigest.getInstance(
                    HASH_ALGORITHM
                );

            byte[] hashBytes =
                messageDigest.digest(
                    rawToken.getBytes(
                        StandardCharsets.UTF_8
                    )
                );

            return HexFormat.of()
                .formatHex(hashBytes);

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(
                "SHA-256 algorithm is unavailable",
                exception
            );
        }
    }

    // ==========================================
    // TOKEN FORMAT VALIDATION
    // ==========================================

    public boolean isValidTokenFormat(
            String rawToken) {

        if (rawToken == null) {
            return false;
        }

        int length = rawToken.length();

        if (length < MIN_TOKEN_LENGTH
                || length > MAX_TOKEN_LENGTH) {

            return false;
        }

        if (!TOKEN_PATTERN.matcher(rawToken).matches()) {
            return false;
        }

        try {

            byte[] decoded =
                Base64.getUrlDecoder()
                    .decode(rawToken);

            if (decoded.length < 32
                    || decoded.length > 128) {

                return false;
            }

            return TOKEN_ENCODER
                .encodeToString(decoded)
                .equals(rawToken);

        } catch (IllegalArgumentException exception) {

            return false;
        }
    }
}