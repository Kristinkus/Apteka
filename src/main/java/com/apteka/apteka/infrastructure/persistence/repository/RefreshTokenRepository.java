package com.apteka.apteka.infrastructure.persistence.repository;

import com.apteka.apteka.infrastructure.persistence.entity.RefreshTokenEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Поиск refresh-токена при обновлении сессии. */
public interface RefreshTokenRepository extends JpaRepository<RefreshTokenEntity, Long> {
    Optional<RefreshTokenEntity> findByToken(String token);
}
