package com.apteka.apteka.domain.exception;

/**
 * Сущность не найдена в хранилище (обычно маппится в HTTP 404).
 */
public class NotFoundException extends RuntimeException {
    /** Описание того, что не найдено. */
    public NotFoundException(String message) {
        super(message);
    }
}
