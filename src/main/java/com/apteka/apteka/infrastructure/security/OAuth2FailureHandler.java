package com.apteka.apteka.infrastructure.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.stereotype.Component;

/**
 * При ошибке OAuth2 перенаправляет на фронтенд с параметрами {@code error} и {@code error_description}.
 */
@Component
public class OAuth2FailureHandler extends SimpleUrlAuthenticationFailureHandler {

    /** Базовый URL фронтенда без завершающего слэша. */
    private final String frontendUrl;

    public OAuth2FailureHandler(@Value("${app.frontend-url}") String frontendUrl) {
        this.frontendUrl = frontendUrl.replaceAll("/$", "");
    }

    /**
     * Формирует сообщение об ошибке (или текст по умолчанию) и редирект на {@code /oauth-callback} с query-параметрами.
     */
    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                         AuthenticationException exception) throws IOException {
        String msg = exception.getMessage() != null ? exception.getMessage() : "Ошибка входа через Google";
        String base = FrontendRedirectBaseResolver.resolve(request, frontendUrl);
        String redirectUrl = base + "/oauth-callback?error=oauth_failed&error_description="
                + URLEncoder.encode(msg, StandardCharsets.UTF_8);
        getRedirectStrategy().sendRedirect(request, response, redirectUrl);
    }
}
