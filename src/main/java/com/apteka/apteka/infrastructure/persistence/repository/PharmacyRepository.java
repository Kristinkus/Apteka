package com.apteka.apteka.infrastructure.persistence.repository;

import com.apteka.apteka.infrastructure.persistence.entity.PharmacyEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/** CRUD по аптекам. */
public interface PharmacyRepository extends JpaRepository<PharmacyEntity, Long> {
}
