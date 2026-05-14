package com.apteka.apteka.application.compare;

import com.apteka.apteka.api.dto.CatalogDtos;
import java.util.List;

/**
 * Стратегия сортировки списка предложений при сравнении препарата по аптекам.
 */
public interface CompareStrategy {
    /**
     * Возвращает новый отсортированный список позиций сравнения.
     *
     * @param items исходные предложения (не {@code null})
     */
    List<CatalogDtos.CompareItem> sort(List<CatalogDtos.CompareItem> items);
}
