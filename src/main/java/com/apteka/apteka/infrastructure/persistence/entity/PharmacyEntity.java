package com.apteka.apteka.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * Аптека: контакты и координаты для расчёта расстояния до пользователя.
 */
@Getter
@Setter
@Entity
@Table(name = "pharmacies")
public class PharmacyEntity extends BaseEntity {

    /** Название точки продаж. */
    @Column(nullable = false)
    private String name;

    /** Полный адрес (для отображения и доставки). */
    @Column(nullable = false)
    private String address;

    /** Контактный телефон аптеки. */
    @Column(nullable = false)
    private String phone;

    /** Широта (WGS-84) для карт и маршрутов. */
    @Column(nullable = false)
    private Double latitude;

    /** Долгота (WGS-84). */
    @Column(nullable = false)
    private Double longitude;
}
