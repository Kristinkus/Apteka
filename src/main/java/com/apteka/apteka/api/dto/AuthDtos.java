package com.apteka.apteka.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * DTO для REST-эндпоинтов аутентификации: регистрация, вход, обновление токенов.
 */
public final class AuthDtos {
    /** Запрещает создание экземпляра утилитного класса. */
    private AuthDtos() {}

    /** Запрос на создание учётной записи с email, паролем и отображаемым именем. */
    public record RegisterRequest(
            @Email String email,
            @NotBlank String password,
            @NotBlank String fullName) {}

    /** Учётные данные для входа по паролю. */
    public record LoginRequest(@Email String email, @NotBlank String password) {}

    /** Пара JWT: краткоживущий access и долгоживущий refresh. */
    public record TokenResponse(String accessToken, String refreshToken) {}

    /** Тело запроса на обновление сессии по refresh-токену. */
    public record RefreshRequest(@NotBlank String refreshToken) {}
}
