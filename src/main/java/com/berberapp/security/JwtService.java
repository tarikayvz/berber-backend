package com.berberapp.security;

import java.util.Date;
import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.berberapp.entity.User;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    private static final String ROLE_CLAIM = "role";

    private static final String TOKEN_VERSION_CLAIM =
            "tokenVersion";

    @Value("${jwt.secret}")
    private String secretKey;

    @Value("${jwt.expiration}")
    private long expiration;

    // ==========================================
    // SIGNING KEY
    // ==========================================

    private SecretKey getSigningKey() {

        byte[] keyBytes =
                Decoders.BASE64.decode(secretKey);

        return Keys.hmacShaKeyFor(keyBytes);
    }

    // ==========================================
    // TOKEN GENERATION
    // ==========================================

    public String generateToken(User user) {

        long currentTime = System.currentTimeMillis();

        return Jwts.builder()
                .subject(user.getEmail())
                .claim(ROLE_CLAIM, user.getRole())
                .claim(
                        TOKEN_VERSION_CLAIM,
                        user.getTokenVersion())
                .issuedAt(new Date(currentTime))
                .expiration(new Date(
                        currentTime + expiration))
                .signWith(getSigningKey())
                .compact();
    }

    // ==========================================
    // CLAIM EXTRACTION
    // ==========================================

    private Claims extractAllClaims(String token) {

        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extractEmail(String token) {

        return extractAllClaims(token)
                .getSubject();
    }

    public String extractRole(String token) {

        return extractAllClaims(token)
                .get(ROLE_CLAIM, String.class);
    }

    public long extractTokenVersion(String token) {

        Claims claims = extractAllClaims(token);

        return getTokenVersionFromClaims(claims);
    }

    private long getTokenVersionFromClaims(
            Claims claims) {

        Long tokenVersion = claims.get(
                TOKEN_VERSION_CLAIM,
                Long.class);

        if (tokenVersion == null
                || tokenVersion < 0) {

            throw new JwtException(
                    "Gecersiz veya eksik token surumu.");
        }

        return tokenVersion;
    }

    // ==========================================
    // BASIC TOKEN VALIDATION
    // ==========================================

    public boolean isTokenValid(String token) {

        try {

            Claims claims = extractAllClaims(token);

            String email = claims.getSubject();

            if (email == null || email.isBlank()) {
                return false;
            }

            getTokenVersionFromClaims(claims);

            return claims.getExpiration() != null;

        } catch (JwtException
                | IllegalArgumentException e) {

            return false;
        }
    }

    // ==========================================
    // USER BASED TOKEN VALIDATION
    // ==========================================

    public boolean isTokenValid(
            String token,
            User user) {

        if (user == null || !user.isActive()) {
            return false;
        }

        try {

            Claims claims = extractAllClaims(token);

            String email = claims.getSubject();

            if (email == null
                    || email.isBlank()
                    || !email.equals(user.getEmail())) {

                return false;
            }

            if (claims.getExpiration() == null) {
                return false;
            }

            long tokenVersion =
                    getTokenVersionFromClaims(claims);

            return tokenVersion ==
                    user.getTokenVersion();

        } catch (JwtException
                | IllegalArgumentException e) {

            return false;
        }
    }
}