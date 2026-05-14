package com.apteka.apteka.api;

import com.apteka.apteka.domain.exception.BusinessException;
import com.apteka.apteka.domain.exception.NotFoundException;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Глобальное преобразование доменных и системных исключений в HTTP-ответы с телом {@code { "error": "..." }}.
 */
@RestControllerAdvice
public class RestExceptionHandler {
    /** Логгер для неожиданных ошибок (5xx). */
    private static final Logger log = LoggerFactory.getLogger(RestExceptionHandler.class);

    /** Ресурс не найден — HTTP 404. */
    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, String> notFound(NotFoundException ex) {
        return Map.of("error", ex.getMessage());
    }

    /** Нарушение бизнес-правил — HTTP 400. */
    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> business(BusinessException ex) {
        return Map.of("error", ex.getMessage());
    }

    /** Ошибка Bean Validation — HTTP 400 с общим сообщением. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> validation(MethodArgumentNotValidException ex) {
        return Map.of("error", "Validation failed");
    }

    /** Резервный обработчик: логирование и HTTP 500 с текстом исключения или общим сообщением. */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Map<String, String> handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return Map.of("error", ex.getMessage() != null ? ex.getMessage() : "Internal Server Error");
    }
}
