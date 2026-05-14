package com.apteka.apteka.application;

/**
 * Доменное событие: заказ успешно создан, слушатели могут инициировать уведомления или аудит.
 *
 * @param orderId идентификатор созданного заказа
 * @param userEmail email покупателя
 */
public record OrderCreatedEvent(Long orderId, String userEmail) {}
