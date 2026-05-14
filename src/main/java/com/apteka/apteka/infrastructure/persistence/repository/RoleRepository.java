package com.apteka.apteka.infrastructure.persistence.repository;

import com.apteka.apteka.domain.model.RoleType;
import com.apteka.apteka.infrastructure.persistence.entity.RoleEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Справочник ролей в БД. */
public interface RoleRepository extends JpaRepository<RoleEntity, Long> {
    /** Находит сущность роли по перечислению домена. */
    Optional<RoleEntity> findByName(RoleType name);
}
