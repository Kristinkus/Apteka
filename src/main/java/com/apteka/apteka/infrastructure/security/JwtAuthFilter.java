package com.apteka.apteka.infrastructure.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Фильтр, выполняемый один раз за запрос: из заголовка {@code Authorization: Bearer ...}
 * извлекает JWT, валидирует его и помещает {@link org.springframework.security.core.Authentication} в контекст.
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {
    /** Сервис разбора и проверки токенов. */
    private final JwtService jwtService;

    public JwtAuthFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    /**
     * При наличии Bearer-токена парсит claims, строит authorities с префиксом {@code ROLE_} и устанавливает аутентификацию.
     * При любой ошибке контекст очищается, цепочка фильтров продолжается.
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                Claims claims = jwtService.parse(token);
                String email = claims.getSubject();
                Object rolesObj = claims.get("roles");
                var authorities = toAuthorities(rolesObj);
                var auth = new UsernamePasswordAuthenticationToken(email, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (Exception ignored) {
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }

    /**
     * Преобразует клейм {@code roles} (список строк) в коллекцию {@link SimpleGrantedAuthority}.
     */
    private static List<SimpleGrantedAuthority> toAuthorities(Object rolesObj) {
        if (rolesObj == null) return Collections.emptyList();
        if (rolesObj instanceof List<?> list) {
            return list.stream()
                    .map(r -> r instanceof String ? (String) r : String.valueOf(r))
                    .filter(s -> !s.isBlank())
                    .map(s -> new SimpleGrantedAuthority("ROLE_" + s))
                    .toList();
        }
        return Collections.emptyList();
    }
}
