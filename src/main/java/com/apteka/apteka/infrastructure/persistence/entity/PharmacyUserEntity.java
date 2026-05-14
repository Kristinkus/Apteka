package com.apteka.apteka.infrastructure.persistence.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * Связь пользователя с ролью PHARMACY и конкретной аптекой (один фармацевт — одна аптека).
 */
@Getter
@Setter
@Entity
@Table(name = "pharmacy_users")
public class PharmacyUserEntity extends BaseEntity {

    /** Учётная запись сотрудника. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    /** Аптека, к которой привязан сотрудник. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pharmacy_id", nullable = false)
    private PharmacyEntity pharmacy;
}
