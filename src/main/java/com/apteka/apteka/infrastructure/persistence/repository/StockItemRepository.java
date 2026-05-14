package com.apteka.apteka.infrastructure.persistence.repository;

import com.apteka.apteka.infrastructure.persistence.entity.StockItemEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Остатки и цены: сравнение цен, заказ, панель аптеки. */
public interface StockItemRepository extends JpaRepository<StockItemEntity, Long> {

    /** Все ненулевые остатки по препарату (для сравнения цен). */
    @Query("""
            select s from StockItemEntity s
            join fetch s.pharmacy p
            join fetch s.drug d
            where d.id = :drugId and s.quantity > 0
            """)
    List<StockItemEntity> findAvailableByDrugId(Long drugId);

    /** Проверка доступности позиции перед списанием. */
    Optional<StockItemEntity> findByIdAndQuantityGreaterThan(Long id, Integer quantity);

    /** Все позиции ассортимента аптеки (с препаратом). */
    @Query("select s from StockItemEntity s join fetch s.drug where s.pharmacy.id = :pharmacyId")
    List<StockItemEntity> findByPharmacyId(Long pharmacyId);

    /** Постранично: остатки одной аптеки. */
    @EntityGraph(attributePaths = {"drug"})
    @Query(value = "select s from StockItemEntity s where s.pharmacy.id = :pharmacyId",
           countQuery = "select count(s) from StockItemEntity s where s.pharmacy.id = :pharmacyId")
    Page<StockItemEntity> findByPharmacyIdPaginated(@Param("pharmacyId") Long pharmacyId, Pageable pageable);

    /** Уникальная пара аптека + препарат. */
    Optional<StockItemEntity> findByPharmacyIdAndDrugId(Long pharmacyId, Long drugId);
}
