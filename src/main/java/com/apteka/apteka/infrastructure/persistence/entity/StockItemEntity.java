package com.apteka.apteka.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/**
 * Остаток препарата в конкретной аптеке: цена и количество на складе.
 */
@Getter
@Setter
@Entity
@Table(name = "stock_items")
public class StockItemEntity extends BaseEntity {

    /** Аптека, где числится остаток. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pharmacy_id", nullable = false)
    private PharmacyEntity pharmacy;

    /** Препарат из каталога. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "drug_id", nullable = false)
    private DrugEntity drug;

    /** Цена продажи в данной аптеке. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    /** Доступное количество упаковок/единиц. */
    @Column(nullable = false)
    private Integer quantity;
}
