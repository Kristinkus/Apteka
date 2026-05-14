package com.apteka.apteka.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * Общие поля сущностей JPA: идентификатор и метки времени создания/обновления.
 */
@Getter
@Setter
@MappedSuperclass
public abstract class BaseEntity {

    /** Первичный ключ (суррогат). */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Момент создания записи (автозаполнение). */
    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    /** Момент последнего изменения записи. */
    @UpdateTimestamp
    @Column(nullable = false)
    private OffsetDateTime updatedAt;
}
