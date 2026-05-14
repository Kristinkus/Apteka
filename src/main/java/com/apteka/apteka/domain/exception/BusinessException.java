package com.apteka.apteka.domain.exception;

/**
 * Ошибка бизнес-логики (некорректные данные, нарушение правил предметной области).
 */
public class BusinessException extends RuntimeException {
    /** Сообщение для клиента API. */
    public BusinessException(String message) {
        super(message);
    }
}
