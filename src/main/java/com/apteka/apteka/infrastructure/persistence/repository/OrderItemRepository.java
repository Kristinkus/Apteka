package com.apteka.apteka.infrastructure.persistence.repository;

import com.apteka.apteka.infrastructure.persistence.entity.OrderItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/** Позиции заказа (стандартный JpaRepository). */
public interface OrderItemRepository extends JpaRepository<OrderItemEntity, Long> {
}
