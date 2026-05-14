package com.apteka.apteka.application.compare;

import com.apteka.apteka.api.dto.CatalogDtos;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Сортировка предложений по возрастанию цены (имя бина {@code price}).
 */
@Component("price")
public class PriceCompareStrategy implements CompareStrategy {
    @Override
    public List<CatalogDtos.CompareItem> sort(List<CatalogDtos.CompareItem> items) {
        return items.stream().sorted(Comparator.comparing(CatalogDtos.CompareItem::price)).toList();
    }
}
