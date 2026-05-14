package com.apteka.apteka.infrastructure.config;

import java.time.Duration;
import org.springframework.boot.ApplicationRunner;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;

/**
 * Конфигурация кэширования на Redis: имена кэшей, TTL и сериализация значений в JSON.
 * При старте приложения очищаются кэши каталога, чтобы избежать устаревших данных после деплоя.
 */
@Configuration
public class CacheConfig {

    /**
     * Создаёт менеджер кэшей с общим TTL 10 минут и отдельными правилами для категорий и препаратов (1 час).
     */
    @Bean
    public CacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        var defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(10))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(new GenericJackson2JsonRedisSerializer()));

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaultConfig)
                .withCacheConfiguration("categories", defaultConfig.entryTtl(Duration.ofHours(1)))
                .withCacheConfiguration("drugs", defaultConfig.entryTtl(Duration.ofHours(1)))
                .build();
    }

    /**
     * После запуска приложения очищает кэши {@code categories}, {@code drugs} и {@code search}.
     * Ошибки очистки игнорируются, чтобы не блокировать старт.
     */
    @Bean
    public ApplicationRunner cacheClearOnStartup(CacheManager cacheManager) {
        return args -> {
            for (String name : java.util.List.of("categories", "drugs", "search")) {
                try {
                    var cache = cacheManager.getCache(name);
                    if (cache != null) cache.clear();
                } catch (Exception ignored) { /* игнорируем ошибки очистки */ }
            }
        };
    }
}
