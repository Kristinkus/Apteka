package com.apteka.apteka.api.dto;

import com.apteka.apteka.domain.model.DeliveryType;

/**
 * Паттерн Builder для пошагового создания {@link CatalogDtos.CreateOrderRequest} в тестах и клиентском коде.
 */
public final class CreateOrderRequestBuilder {
    /** Идентификатор позиции склада (остатка в аптеке). */
    private Long stockItemId;
    /** Количество заказываемых единиц (по умолчанию 1). */
    private int quantity = 1;
    /** Телефон для связи по заказу. */
    private String phone;
    /** Способ получения: самовывоз или доставка (по умолчанию самовывоз). */
    private DeliveryType deliveryType = DeliveryType.PICKUP;
    /** Адрес доставки; для самовывоза в {@link #build()} обнуляется. */
    private String deliveryAddress;

    /** Скрытый конструктор; используйте {@link #builder()}. */
    private CreateOrderRequestBuilder() {}

    /** Создаёт новый экземпляр строителя. */
    public static CreateOrderRequestBuilder builder() {
        return new CreateOrderRequestBuilder();
    }

    /** Задаёт идентификатор позиции склада. */
    public CreateOrderRequestBuilder stockItemId(Long stockItemId) {
        this.stockItemId = stockItemId;
        return this;
    }

    /** Задаёт количество. */
    public CreateOrderRequestBuilder quantity(int quantity) {
        this.quantity = quantity;
        return this;
    }

    /** Задаёт телефон. */
    public CreateOrderRequestBuilder phone(String phone) {
        this.phone = phone;
        return this;
    }

    /** Задаёт тип доставки. */
    public CreateOrderRequestBuilder deliveryType(DeliveryType deliveryType) {
        this.deliveryType = deliveryType;
        return this;
    }

    /** Задаёт адрес доставки (используется при {@link DeliveryType#DELIVERY}). */
    public CreateOrderRequestBuilder deliveryAddress(String deliveryAddress) {
        this.deliveryAddress = deliveryAddress;
        return this;
    }

    /**
     * Собирает неизменяемый запрос; для самовывоза адрес доставки не передаётся в запись.
     */
    public CatalogDtos.CreateOrderRequest build() {
        return new CatalogDtos.CreateOrderRequest(
                stockItemId,
                quantity,
                phone,
                deliveryType,
                deliveryType == DeliveryType.DELIVERY ? deliveryAddress : null);
    }
}
