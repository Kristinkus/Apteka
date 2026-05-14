package com.apteka.apteka.application;

import com.apteka.apteka.domain.annotation.AllowedSort;
import com.apteka.apteka.domain.exception.BusinessException;
import java.lang.reflect.Field;
import java.util.Arrays;
import org.springframework.stereotype.Service;

/**
 * Рефлексивная проверка полей, помеченных {@link com.apteka.apteka.domain.annotation.AllowedSort}: значение должно входить в список допустимых.
 */
@Service
public class SortValidationService {
    /**
     * Обходит поля {@code source}, для каждого с аннотацией {@link com.apteka.apteka.domain.annotation.AllowedSort}
     * сравнивает строковое значение с разрешённым набором.
     *
     * @param source объект с полями для валидации (например, {@link com.apteka.apteka.api.dto.CompareQuery})
     */
    public void validate(Object source) {
        for (Field field : source.getClass().getDeclaredFields()) {
            var annotation = field.getAnnotation(AllowedSort.class);
            if (annotation == null) continue;
            field.setAccessible(true);
            try {
                var value = String.valueOf(field.get(source));
                if (!Arrays.asList(annotation.values()).contains(value)) {
                    throw new BusinessException("Unsupported sort: " + value);
                }
            } catch (IllegalAccessException e) {
                throw new BusinessException("Sort validation error");
            }
        }
    }
}
