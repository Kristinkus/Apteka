package com.apteka.apteka;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

/**
 * Точка входа Spring Boot-приложения «Аптека».
 * Включает сканирование компонентов и поддержку кэширования (Redis).
 */
@SpringBootApplication
@EnableCaching
public class AptekaApplication {

    /** Запуск встроенного веб-сервера и контекста приложения. */
    public static void main(String[] args) {
        SpringApplication.run(AptekaApplication.class, args);
    }

}
