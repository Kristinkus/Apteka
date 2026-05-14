package com.apteka.apteka.infrastructure.persistence.repository;

import com.apteka.apteka.infrastructure.persistence.entity.OrderEntity;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Заказы: выборки для клиента («Мои заказы») и для аптеки. */
public interface OrderRepository extends JpaRepository<OrderEntity, Long> {
    /** Все заказы пользователя, новые сверху (без пагинации). */
    @Query("select o from OrderEntity o join fetch o.pharmacy join fetch o.user where o.user.id = :userId order by o.createdAt desc")
    List<OrderEntity> findByUserIdOrderByCreatedAtDesc(@Param("userId") Long userId);

    /** То же с пагинацией. */
    @EntityGraph(attributePaths = {"pharmacy", "user"})
    @Query(value = "select o from OrderEntity o where o.user.id = :userId order by o.createdAt desc",
           countQuery = "select count(o) from OrderEntity o where o.user.id = :userId")
    Page<OrderEntity> findByUserIdOrderByCreatedAtDesc(@Param("userId") Long userId, Pageable pageable);

    /** Заказы, поступившие в указанную аптеку. */
    @Query("select o from OrderEntity o join fetch o.pharmacy join fetch o.user where o.pharmacy.id = :pharmacyId order by o.createdAt desc")
    List<OrderEntity> findByPharmacyIdOrderByCreatedAtDesc(@Param("pharmacyId") Long pharmacyId);

    /** С пагинацией — для панели аптеки. */
    @EntityGraph(attributePaths = {"pharmacy", "user"})
    @Query(value = "select o from OrderEntity o where o.pharmacy.id = :pharmacyId order by o.createdAt desc",
           countQuery = "select count(o) from OrderEntity o where o.pharmacy.id = :pharmacyId")
    Page<OrderEntity> findByPharmacyIdOrderByCreatedAtDesc(@Param("pharmacyId") Long pharmacyId, Pageable pageable);
}
