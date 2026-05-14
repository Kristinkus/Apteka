package com.apteka.apteka.infrastructure.persistence.repository;

import com.apteka.apteka.infrastructure.persistence.entity.DrugCategoryEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Категории препаратов для выпадающего списка на фронте. */
public interface DrugCategoryRepository extends JpaRepository<DrugCategoryEntity, Long> {
    /** Отсортированный по названию список. */
    List<DrugCategoryEntity> findAllByOrderByNameAsc();
}
