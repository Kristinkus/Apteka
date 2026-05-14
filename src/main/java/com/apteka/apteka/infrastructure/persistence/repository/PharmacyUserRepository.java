package com.apteka.apteka.infrastructure.persistence.repository;

import com.apteka.apteka.infrastructure.persistence.entity.PharmacyUserEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Связь фармацевта с аптекой: узнать аптеку по user id. */
public interface PharmacyUserRepository extends JpaRepository<PharmacyUserEntity, Long> {
    Optional<PharmacyUserEntity> findByUser_Id(Long userId);
}
