package com.apteka.apteka.application.compare;

import com.apteka.apteka.api.dto.CatalogDtos;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Сортировка по расстоянию до пользователя; неизвестное расстояние трактуется как максимально большое (имя бина {@code distance}).
 */
@Component("distance")
public class DistanceCompareStrategy implements CompareStrategy {
    @Override
    public List<CatalogDtos.CompareItem> sort(List<CatalogDtos.CompareItem> items) {
        return items.stream()
                .sorted(Comparator.comparing(i -> i.distanceKm() == null ? Double.MAX_VALUE : i.distanceKm()))
                .toList();
    }
}
