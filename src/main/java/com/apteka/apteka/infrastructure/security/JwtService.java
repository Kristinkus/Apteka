package com.apteka.apteka.infrastructure.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Сервис выпуска и разбора JWT access-токенов (HMAC по секрету из конфигурации).
 * В токен кладутся subject (email), идентификатор пользователя, ФИО и список ролей.
 */
@Service
public class JwtService {
    /** Ключ подписи HMAC-SHA, построенный из {@code app.jwt.secret}. */
    private final SecretKey key;
    /** Срок жизни access-токена в минутах ({@code app.jwt.access-expiration-minutes}). */
    private final long accessMinutes;

    /**
     * @param secret секрет в UTF-8 для формирования ключа подписи
     * @param accessMinutes время жизни access-токена в минутах
     */
    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.access-expiration-minutes}") long accessMinutes) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessMinutes = accessMinutes;
    }

    /**
     * Формирует подписанный access-токен с клеймами {@code uid}, {@code fullName} и {@code roles}.
     */
    public String generateAccessToken(Long userId, String email, String fullName, List<String> roles) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(email)
                .claim("uid", userId)
                .claim("fullName", fullName != null ? fullName : email)
                .claim("roles", roles)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessMinutes, ChronoUnit.MINUTES)))
                .signWith(key)
                .compact();
    }

    /**
     * Парсит и проверяет подпись JWT, возвращает полезную нагрузку (claims).
     *
     * @param token строка JWT без префикса Bearer
     */
    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
}
