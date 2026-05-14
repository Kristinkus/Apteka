package com.apteka.apteka.infrastructure.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Базовый URL фронтенда для редиректа после OAuth: при прокси (Vite, nginx) — из запроса;
 * при прямом заходе на порт Spring (8080/8082) — из {@code app.frontend-url}.
 */
public final class FrontendRedirectBaseResolver {

    private FrontendRedirectBaseResolver() {}

    /**
     * @param request текущий HTTP-запрос (callback OAuth или иной)
     * @param configured значение {@code app.frontend-url} без завершающего «/»
     */
    public static String resolve(HttpServletRequest request, String configured) {
        String cfg = trimTrailingSlash(configured);
        int port = request.getServerPort();
        if (port == 8080 || port == 8081 || port == 8082) {
            return cfg;
        }
        try {
            var uri = ServletUriComponentsBuilder.fromRequest(request)
                    .replacePath("")
                    .replaceQuery("")
                    .build()
                    .normalize()
                    .toUri();
            String host = uri.getHost();
            if (host == null || host.isBlank() || "backend".equalsIgnoreCase(host)) {
                return cfg;
            }
            String scheme = uri.getScheme() != null ? uri.getScheme() : "http";
            int p = uri.getPort();
            boolean defaultPort = ("http".equalsIgnoreCase(scheme) && p == 80)
                    || ("https".equalsIgnoreCase(scheme) && p == 443)
                    || p <= 0;
            String origin = scheme + "://" + host + (defaultPort ? "" : ":" + p);
            return trimTrailingSlash(origin);
        } catch (Exception ignored) {
            return cfg;
        }
    }

    private static String trimTrailingSlash(String s) {
        if (s == null || s.isBlank()) {
            return "";
        }
        return s.replaceAll("/+$", "");
    }
}
