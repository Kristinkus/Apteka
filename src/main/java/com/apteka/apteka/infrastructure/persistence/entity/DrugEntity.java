package com.apteka.apteka.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * Лекарственный препарат в каталоге и связь с категориями (many-to-many).
 */
@Getter
@Setter
@Entity
@Table(name = "drugs")
public class DrugEntity extends BaseEntity {

    /** Торговое название. */
    @Column(nullable = false)
    private String tradeName;

    /** Действующее вещество. */
    @Column(nullable = false)
    private String activeIngredient;

    /** Лекарственная форма (таблетки, капли и т.д.). */
    @Column(nullable = false)
    private String form;

    /** Дозировка. */
    @Column(nullable = false)
    private String dosage;

    /** Производитель. */
    @Column(nullable = false)
    private String manufacturer;

    /** Требуется ли рецепт врача. */
    @Column(nullable = false)
    private boolean prescriptionRequired;

    /** Произвольное текстовое описание. */
    @Column(columnDefinition = "TEXT")
    private String description;

    /** Категории препарата (ленивая загрузка). */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "drug_category",
            joinColumns = @JoinColumn(name = "drug_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id"))
    private List<DrugCategoryEntity> categories = new ArrayList<>();
}
