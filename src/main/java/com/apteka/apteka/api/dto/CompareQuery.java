package com.apteka.apteka.api.dto;

import com.apteka.apteka.domain.annotation.AllowedSort;

/**
 * Обёртка над параметром сортировки сравнения аптек; значение проверяется аннотацией {@link AllowedSort}.
 */
public class CompareQuery {
    /** Режим сортировки: {@code price} или {@code distance}. */
    @AllowedSort(values = {"price", "distance"})
    private final String sort;

    public CompareQuery(String sort) {
        this.sort = sort;
    }

    /** Возвращает строку режима сортировки для передачи в сервис каталога. */
    public String getSort() {
        return sort;
    }
}
