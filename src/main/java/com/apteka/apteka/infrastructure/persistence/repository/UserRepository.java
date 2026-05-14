package com.apteka.apteka.infrastructure.persistence.repository;

import com.apteka.apteka.domain.model.RoleType;
import com.apteka.apteka.infrastructure.persistence.entity.UserEntity;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Доступ к таблице пользователей и выборки по роли (админка). */
public interface UserRepository extends JpaRepository<UserEntity, Long> {
    /** Поиск учётной записи по email (логин, OAuth). */
    Optional<UserEntity> findByEmail(String email);
    /** Постраничный список пользователей с указанной ролью. */
    Page<UserEntity> findByRoles_Name(RoleType name, Pageable pageable);
}
