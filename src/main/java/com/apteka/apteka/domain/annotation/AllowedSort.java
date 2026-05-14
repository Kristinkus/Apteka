package com.apteka.apteka.domain.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Допустимые значения параметра сортировки (для валидации запросов сравнения цен).
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AllowedSort {
    /** Список разрешённых строк сортировки (например price, distance). */
    String[] values();
}
