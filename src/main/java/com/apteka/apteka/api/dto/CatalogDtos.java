package com.apteka.apteka.api.dto;

import com.apteka.apteka.domain.model.DeliveryType;
import com.apteka.apteka.domain.model.OrderStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

/**
 * DTO публичного каталога и пользовательских заказов: карточки препаратов, сравнение, оформление заказа, пагинация.
 */
public final class CatalogDtos {
    /** Запрещает создание экземпляра утилитного класса. */
    private CatalogDtos() {}

    /** Краткая карточка препарата в результатах поиска. */
    public record DrugCard(Long id, String tradeName, String activeIngredient, String form, String dosage, String manufacturer,
            String description, java.util.List<String> categories) {}

    /** Детальная страница препарата с признаком рецептурности. */
    public record DrugDetail(Long id, String tradeName, String activeIngredient, String form, String dosage, String manufacturer,
            String description, java.util.List<String> categories, boolean prescriptionRequired) {}

    /** Строка сравнения: аптека, цена, остаток, расстояние до пользователя (если заданы координаты). */
    public record CompareItem(
            Long stockItemId,
            Long pharmacyId,
            String pharmacyName,
            String address,
            BigDecimal price,
            Integer quantity,
            Double distanceKm,
            Double latitude,
            Double longitude) {}

    /** Элемент списка категорий. */
    public record CategoryItem(Long id, String name) {}

    /** Тело запроса на создание заказа из позиции склада. */
    public record CreateOrderRequest(
            @NotNull Long stockItemId,
            @Min(1) int quantity,
            @NotBlank String phone,
            @NotNull DeliveryType deliveryType,
            String deliveryAddress) {}

    /** Краткое описание заказа для личного кабинета пользователя. */
    public record OrderCard(Long orderId, String orderNumber, String pharmacyName, String pharmacyAddress,
            String pharmacyPhone, String phone, DeliveryType deliveryType, String deliveryAddress, OrderStatus status) {}

    /** Ответ геосервиса с расстоянием в километрах. */
    public record DistanceResponse(Double distanceKm) {}

    /** Универсальная страница с контентом и метаданными пагинации. */
    public record GenericPage<T>(List<T> content, long totalElements, int page, int size) {}
}
