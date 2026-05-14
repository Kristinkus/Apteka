package com.apteka.apteka.api.dto;

import com.apteka.apteka.domain.model.DeliveryType;
import com.apteka.apteka.domain.model.OrderStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * DTO для административных и аптекарских операций: препараты, аптеки, склад, заказы, пользователи, категории.
 */
public final class AdminDtos {
    /** Запрещает создание экземпляра утилитного класса. */
    private AdminDtos() {}

    /** Создание препарата: реквизиты и список идентификаторов категорий. */
    public record DrugCreate(String tradeName, String activeIngredient, String form, String dosage, String manufacturer, boolean prescriptionRequired, String description, java.util.List<Long> categoryIds) {}

    /** Обновление препарата: все обязательные поля и категории (пустой список снимает привязки). */
    public record DrugUpdate(@NotBlank String tradeName, @NotBlank String activeIngredient, @NotBlank String form, @NotBlank String dosage, @NotBlank String manufacturer, boolean prescriptionRequired, String description, java.util.List<Long> categoryIds) {}

    /** Краткое представление аптеки на карте и в списках. */
    public record PharmacyCard(Long id, String name, String address, String phone, double latitude, double longitude) {}

    /** Создание аптеки с координатами и контактами. */
    public record PharmacyCreate(String name, String address, String phone, double latitude, double longitude) {}

    /** Создание аптеки вместе с учётной записью фармацевта (email, пароль, ФИО). */
    public record PharmacyWithPharmacistCreate(String name, String address, String phone, double latitude, double longitude,
            @NotBlank String pharmacistEmail, @NotBlank String pharmacistPassword, @NotBlank String pharmacistFullName) {}

    /** Полное обновление реквизитов и координат аптеки. */
    public record PharmacyUpdate(@NotBlank String name, @NotBlank String address, @NotBlank String phone, double latitude, double longitude) {}

    /** Изменение цены и количества на складе. */
    public record StockItemUpdate(@NotNull BigDecimal price, @NotNull Integer quantity) {}

    /** Добавление препарата на склад аптеки. */
    public record StockItemCreate(@NotNull Long drugId, @NotNull BigDecimal price, @NotNull Integer quantity) {}

    /** Новый статус заказа при смене вручную. */
    public record OrderStatusUpdate(@NotNull OrderStatus status) {}

    /** Детальное представление заказа для админа и аптеки (контакты, доставка, статус). */
    public record OrderDetail(Long orderId, String orderNumber, Long pharmacyId, String pharmacyName, String pharmacyAddress,
            Long userId, String userEmail, String userFullName, String phone, DeliveryType deliveryType, String deliveryAddress, OrderStatus status) {}

    /** Частичное обновление данных аптеки сотрудником (только переданные поля). */
    public record PharmacyMyUpdate(String name, String address, String phone) {}

    /** Карточка пользователя со списком ролей. */
    public record UserCard(Long id, String email, String fullName, java.util.List<String> roles) {}

    /** Связь фармацевта с аптекой для админ-списка. */
    public record PharmacistCard(Long id, String email, String fullName, Long pharmacyId, String pharmacyName) {}

    /** Создание категории препаратов. */
    public record CategoryCreate(@NotBlank String name) {}

    /** Идентификатор и название категории. */
    public record CategoryItem(Long id, String name) {}
}
