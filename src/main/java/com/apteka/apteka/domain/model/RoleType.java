package com.apteka.apteka.domain.model;

/**
 * Роли пользователей в системе (RBAC).
 */
public enum RoleType {
    /** Обычный клиент: заказы, каталог. */
    USER,
    /** Сотрудник аптеки: заказы и остатки своей аптеки. */
    PHARMACY,
    /** Администратор: полный доступ к данным. */
    ADMIN
}
