package com.apteka.apteka.domain.model;

/**
 * Жизненный цикл заказа (бронирования) в доменной модели.
 */
public enum OrderStatus {
    /** Заказ только что создан. */
    CREATED,
    /** Подтверждён аптекой. */
    CONFIRMED,
    /** Отменён. */
    CANCELLED,
    /** Выдан клиенту / завершён. */
    COMPLETED
}
