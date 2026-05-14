package com.apteka.apteka.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.util.HashSet;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;

/**
 * Пользователь системы: учётные данные и набор ролей (many-to-many через user_roles).
 */
@Getter
@Setter
@Entity
@Table(name = "users")
public class UserEntity extends BaseEntity {

    /** Уникальный email (логин). */
    @Column(nullable = false, unique = true)
    private String email;

    /** Хэш пароля (BCrypt), для OAuth — технический пароль. */
    @Column(nullable = false)
    private String passwordHash;

    /** Отображаемое ФИО. */
    @Column(nullable = false)
    private String fullName;

    /** Роли пользователя подгружаются сразу (EAGER) для проверок в Security. */
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id"))
    private Set<RoleEntity> roles = new HashSet<>();
}
