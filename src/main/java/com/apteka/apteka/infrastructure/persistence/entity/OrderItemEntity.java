package com.apteka.apteka.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/**
 * Строка заказа: позиция по конкретному остатку (stock_item) с количеством и ценой на момент покупки.
 */
@Getter
@Setter
@Entity
@Table(name = "order_items")
public class OrderItemEntity extends BaseEntity {

    /** Родительский заказ. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private OrderEntity order;

    /** Выбранное ценовое предложение в аптеке. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "stock_item_id", nullable = false)
    private StockItemEntity stockItem;

    /** Количество единиц товара. */
    @Column(nullable = false)
    private Integer quantity;

    /** Цена за единицу на момент оформления (снимок). */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal itemPrice;
}
