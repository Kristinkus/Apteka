package com.apteka.apteka.api;

import com.apteka.apteka.api.dto.AuthDtos;
import com.apteka.apteka.application.AuthService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API регистрации, входа по паролю, обновления refresh-токена и списка OAuth2-провайдеров.
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    /** Сервис аутентификации и выдачи JWT. */
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** Регистрация нового пользователя с ролью USER и выдача пары токенов. */
    @PostMapping("/register")
    public AuthDtos.TokenResponse register(@Valid @RequestBody AuthDtos.RegisterRequest request) {
        return authService.register(request);
    }

    /** Вход по email и паролю; при успехе возвращаются access и refresh токены. */
    @PostMapping("/login")
    public AuthDtos.TokenResponse login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        return authService.login(request);
    }

    /** Обмен действующего refresh-токена на новую пару access/refresh. */
    @PostMapping("/refresh")
    public AuthDtos.TokenResponse refresh(@Valid @RequestBody AuthDtos.RefreshRequest request) {
        return authService.refresh(request.refreshToken());
    }

    /**
     * Возвращает список доступных OAuth2-провайдеров (например, Google), если задан {@code GOOGLE_CLIENT_ID}.
     */
    @GetMapping("/oauth2/providers")
    public List<Map<String, String>> oauth2Providers(
            @Value("${GOOGLE_CLIENT_ID:}") String googleClientId) {
        if (googleClientId != null && !googleClientId.isBlank()) {
            return List.of(Map.of(
                    "id", "google",
                    "name", "Google",
                    "url", "/oauth2/authorization/google"));
        }
        return List.of();
    }
}
