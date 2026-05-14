package com.apteka.apteka.application;

import com.apteka.apteka.domain.annotation.AllowedSort;
import com.apteka.apteka.domain.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Тесты валидации параметра сортировки сравнения цен. */
@ExtendWith(MockitoExtension.class)
class SortValidationServiceTest {

    SortValidationService service = new SortValidationService();

    @Test
    @DisplayName("Валидация: допустимое значение sort")
    void validate_allowedValue() {
        var query = new TestCompareQuery("price");
        assertThatCode(() -> service.validate(query)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Валидация: недопустимое значение sort")
    void validate_unsupportedValue() {
        var query = new TestCompareQuery("invalid");
        assertThatThrownBy(() -> service.validate(query))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Unsupported sort");
    }

    @Test
    @DisplayName("Валидация: distance допустим")
    void validate_distanceAllowed() {
        var query = new TestCompareQuery("distance");
        assertThatCode(() -> service.validate(query)).doesNotThrowAnyException();
    }

    static class TestCompareQuery {
        @AllowedSort(values = {"price", "distance"})
        String sort;

        TestCompareQuery(String sort) {
            this.sort = sort;
        }
    }
}
