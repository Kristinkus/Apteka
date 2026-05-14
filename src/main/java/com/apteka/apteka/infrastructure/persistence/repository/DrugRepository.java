package com.apteka.apteka.infrastructure.persistence.repository;

import com.apteka.apteka.infrastructure.persistence.entity.DrugEntity;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Каталог препаратов: поиск по названию/веществу, фильтр по категории, подгрузка категорий.
 */
public interface DrugRepository extends JpaRepository<DrugEntity, Long> {

    /** Поиск по подстроке в названии или действующем веществе, с категориями. */
    @EntityGraph(attributePaths = {"categories"})
    @Query("""
            select d from DrugEntity d
            where lower(d.tradeName) like lower(concat('%', :query, '%'))
               or lower(d.activeIngredient) like lower(concat('%', :query, '%'))
            """)
    Page<DrugEntity> findByTradeNameOrIngredientWithCategories(@Param("query") String query, Pageable pageable);

    @EntityGraph(attributePaths = {"categories"})
    @Query("""
            select distinct d from DrugEntity d
            join d.categories c
            where c.id = :categoryId
            and (lower(d.tradeName) like lower(concat('%', :query, '%'))
                 or lower(d.activeIngredient) like lower(concat('%', :query, '%')))
            """)
    Page<DrugEntity> findByCategoryAndQuery(@Param("categoryId") Long categoryId, @Param("query") String query, Pageable pageable);

    /** Все препараты выбранной категории. */
    @EntityGraph(attributePaths = {"categories"})
    @Query("select distinct d from DrugEntity d join d.categories c where c.id = :categoryId")
    Page<DrugEntity> findByCategoryId(@Param("categoryId") Long categoryId, Pageable pageable);

    /** Полный каталог с категориями (пагинация). */
    @EntityGraph(attributePaths = {"categories"})
    @Query("select d from DrugEntity d")
    Page<DrugEntity> findAllWithCategories(Pageable pageable);

    /** Одна карточка препарата с категориями по id. */
    @EntityGraph(attributePaths = {"categories"})
    @Query("select d from DrugEntity d where d.id = :id")
    Optional<DrugEntity> findByIdWithCategories(@Param("id") Long id);
}
