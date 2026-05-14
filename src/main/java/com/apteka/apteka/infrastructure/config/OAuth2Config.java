package com.apteka.apteka.infrastructure.config;

import com.apteka.apteka.infrastructure.security.OAuth2FailureHandler;
import com.apteka.apteka.infrastructure.security.OAuth2SuccessHandler;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfigurationSource;

/**
 * Конфигурация входа через Google OAuth2. Активируется только при непустом {@code GOOGLE_CLIENT_ID}.
 * Регистрирует клиента Google и отдельную цепочку фильтров для путей {@code /oauth2/**} и {@code /login/oauth2/**}.
 */
@Configuration
@EnableWebSecurity
@ConditionalOnExpression("!'${GOOGLE_CLIENT_ID:}'.isEmpty()")
public class OAuth2Config {

    /**
     * Репозиторий регистраций OAuth2: один клиент {@code google} с scope openid, email, profile.
     */
    @Bean
    public ClientRegistrationRepository clientRegistrationRepository(
            @org.springframework.beans.factory.annotation.Value("${GOOGLE_CLIENT_ID}") String clientId,
            @org.springframework.beans.factory.annotation.Value("${GOOGLE_CLIENT_SECRET:}") String clientSecret) {
        ClientRegistration registration = ClientRegistration
                .withRegistrationId("google")
                .clientId(clientId)
                .clientSecret(clientSecret)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                .scope("openid", "email", "profile")
                .authorizationUri("https://accounts.google.com/o/oauth2/v2/auth")
                .tokenUri("https://oauth2.googleapis.com/token")
                .userInfoUri("https://openidconnect.googleapis.com/v1/userinfo")
                .jwkSetUri("https://www.googleapis.com/oauth2/v3/certs")
                .issuerUri("https://accounts.google.com")
                .userNameAttributeName("sub")
                .build();
        return new InMemoryClientRegistrationRepository(registration);
    }

    /**
     * Цепочка с наивысшим приоритетом для OAuth2-логина: CORS, отключение CSRF, делегирование
     * успеха и ошибки кастомным обработчикам.
     */
    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public SecurityFilterChain oauth2SecurityChain(
            HttpSecurity http,
            OAuth2SuccessHandler oauth2SuccessHandler,
            OAuth2FailureHandler oauth2FailureHandler,
            CorsConfigurationSource corsConfigurationSource) throws Exception {
        return http
                .securityMatchers(matchers -> matchers
                        .requestMatchers("/oauth2/**", "/login/oauth2/**"))
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .oauth2Login(oauth2 -> oauth2
                        .successHandler(oauth2SuccessHandler)
                        .failureHandler(oauth2FailureHandler))
                .build();
    }
}
