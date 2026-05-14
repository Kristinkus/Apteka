package com.apteka.apteka.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * Долгоживущий refresh-токен для обновления JWT access-токена без повторного входа.
 */
@Getter
@Setter
@Entity
@Table(name = "refresh_tokens")
public class RefreshTokenEntity extends BaseEntity {

    /** Владелец токена. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    /** Непрозрачное значение токена (хранится в БД). */
    @Column(nullable = false, unique = true)
    private String token;

    /** Момент истечения срока действия. */
    @Column(nullable = false)
    private OffsetDateTime expiresAt;
}
