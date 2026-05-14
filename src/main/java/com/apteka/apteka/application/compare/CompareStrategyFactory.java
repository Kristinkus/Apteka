package com.apteka.apteka.application.compare;

import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Фабрика стратегий сравнения: Spring собирает все бины {@link CompareStrategy} в карту по имени компонента.
 */
@Component
public class CompareStrategyFactory {
    /** Карта {@code имя стратегии → реализация} (например, {@code price}, {@code distance}). */
    private final Map<String, CompareStrategy> strategies;

    public CompareStrategyFactory(Map<String, CompareStrategy> strategies) {
        this.strategies = strategies;
    }

    /**
     * Возвращает стратегию по ключу сортировки; при неизвестном ключе — стратегию {@code price}.
     */
    public CompareStrategy get(String sort) {
        return strategies.getOrDefault(sort, strategies.get("price"));
    }
}
