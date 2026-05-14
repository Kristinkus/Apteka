package com.apteka.apteka.application;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Слушатель {@link OrderCreatedEvent}: пока только запись в лог (точка расширения для уведомлений).
 */
@Slf4j
@Component
public class OrderCreatedListener {
    /** Обработка события создания заказа. */
    @EventListener
    public void onOrderCreated(OrderCreatedEvent event) {
        log.info("Order {} created for {}", event.orderId(), event.userEmail());
    }
}
