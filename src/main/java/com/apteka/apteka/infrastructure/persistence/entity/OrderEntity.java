package com.apteka.apteka.infrastructure.persistence.entity;

import com.apteka.apteka.domain.model.DeliveryType;
import com.apteka.apteka.domain.model.OrderStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * Заказ пользователя в аптеке: статус, контакт, способ получения.
 */
@Getter
@Setter
@Entity
@Table(name = "orders")
public class OrderEntity extends BaseEntity {

    /** Клиент, оформивший заказ. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    /** Аптека исполнения. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pharmacy_id", nullable = false)
    private PharmacyEntity pharmacy;

    /** Текущий этап обработки заказа. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    /** Человекочитаемый номер заказа (уникален). */
    @Column(nullable = false, unique = true, length = 48)
    private String orderNumber;

    /** Телефон для связи по заказу. */
    @Column(nullable = false, length = 20)
    private String phone;

    /** Самовывоз или доставка. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DeliveryType deliveryType;

    /** Адрес доставки; для самовывоза может быть null. */
    @Column(length = 500)
    private String deliveryAddress;
}
