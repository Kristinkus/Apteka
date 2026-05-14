package com.apteka.apteka.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * Регистрация HTTP-клиента Spring {@link RestClient} для вызовов внешних API (погода, маршруты и т.д.).
 */
@Configuration
public class HttpClientConfig {
    /**
     * Базовый {@link RestClient} без преднастроенного base URL — URI задаётся в сервисах.
     */
    @Bean
    public RestClient restClient() {
        return RestClient.builder().build();
    }
}
