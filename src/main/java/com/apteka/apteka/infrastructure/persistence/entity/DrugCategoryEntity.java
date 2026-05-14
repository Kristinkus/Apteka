package com.apteka.apteka.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * Категория препаратов для фильтрации в каталоге.
 */
@Getter
@Setter
@Entity
@Table(name = "drug_categories")
public class DrugCategoryEntity extends BaseEntity {

    /** Уникальное название категории. */
    @Column(nullable = false, unique = true, length = 100)
    private String name;
}
