package com.apteka.apteka.infrastructure.security;

import com.apteka.apteka.application.AuthService;
import com.apteka.apteka.api.dto.AuthDtos;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

/**
 * После успешного OAuth2-логина находит или создаёт пользователя, выдаёт пару JWT и перенаправляет
 * на фронтенд с токенами в query-параметрах страницы {@code /oauth-callback}.
 */
@Component
public class OAuth2SuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    /** Сервис для привязки Google-аккаунта к локальному пользователю и выпуска токенов. */
    private final AuthService authService;
    /** Базовый URL фронтенда без завершающего слэша. */
    private final String frontendUrl;

    public OAuth2SuccessHandler(
            AuthService authService,
            @Value("${app.frontend-url}") String frontendUrl) {
        this.authService = authService;
        this.frontendUrl = frontendUrl.replaceAll("/$", "");
    }

    /**
     * Извлекает email и имя из атрибутов {@link OAuth2User}, вызывает {@link AuthService#findOrCreateOAuthUser}
     * и выполняет редирект с URL-кодированными {@code accessToken} и {@code refreshToken}.
     */
    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        OAuth2User oauth2User = (OAuth2User) authentication.getPrincipal();
        Map<String, Object> attrs = oauth2User.getAttributes();

        String email = (String) attrs.get("email");
        if (email == null || email.isBlank()) {
            String sub = attrs.get("sub") != null ? String.valueOf(attrs.get("sub")) : "";
            email = !sub.isBlank() ? "google-" + sub + "@oauth.local" : "google-unknown@oauth.local";
        }
        String fullName = (String) attrs.get("name");
        if (fullName == null || fullName.isBlank()) {
            fullName = (String.valueOf(attrs.getOrDefault("given_name", "")).trim() + " "
                            + String.valueOf(attrs.getOrDefault("family_name", "")).trim())
                    .trim();
        }
        if (fullName.isBlank()) {
            fullName = email;
        }

        AuthDtos.TokenResponse tokens = authService.findOrCreateOAuthUser(email, fullName);
        String base = FrontendRedirectBaseResolver.resolve(request, frontendUrl);
        String redirectUrl = base + "/oauth-callback?accessToken=" + URLEncoder.encode(tokens.accessToken(), StandardCharsets.UTF_8)
                + "&refreshToken=" + URLEncoder.encode(tokens.refreshToken(), StandardCharsets.UTF_8);
        getRedirectStrategy().sendRedirect(request, response, redirectUrl);
    }
}
