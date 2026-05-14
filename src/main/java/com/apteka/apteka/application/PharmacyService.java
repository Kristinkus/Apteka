package com.apteka.apteka.application;

import com.apteka.apteka.api.dto.AdminDtos;
import com.apteka.apteka.infrastructure.persistence.entity.PharmacyEntity;
import com.apteka.apteka.api.dto.CatalogDtos;
import com.apteka.apteka.domain.exception.BusinessException;
import com.apteka.apteka.domain.exception.NotFoundException;
import com.apteka.apteka.domain.model.OrderStatus;
import com.apteka.apteka.infrastructure.persistence.entity.OrderEntity;
import com.apteka.apteka.infrastructure.persistence.entity.StockItemEntity;
import com.apteka.apteka.infrastructure.persistence.repository.OrderRepository;
import com.apteka.apteka.infrastructure.persistence.repository.PharmacyRepository;
import com.apteka.apteka.infrastructure.persistence.repository.PharmacyUserRepository;
import com.apteka.apteka.infrastructure.persistence.repository.DrugRepository;
import com.apteka.apteka.infrastructure.persistence.repository.StockItemRepository;
import com.apteka.apteka.infrastructure.persistence.repository.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Операции сотрудника аптеки: определение своей аптеки по пользователю, заказы, склад.
 */
@Service
public class PharmacyService {
    private final PharmacyUserRepository pharmacyUserRepository;
    private final PharmacyRepository pharmacyRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final StockItemRepository stockItemRepository;
    private final DrugRepository drugRepository;

    public PharmacyService(PharmacyUserRepository pharmacyUserRepository, PharmacyRepository pharmacyRepository,
                           UserRepository userRepository, OrderRepository orderRepository, StockItemRepository stockItemRepository,
                           DrugRepository drugRepository) {
        this.pharmacyUserRepository = pharmacyUserRepository;
        this.pharmacyRepository = pharmacyRepository;
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.stockItemRepository = stockItemRepository;
        this.drugRepository = drugRepository;
    }

    /** Карточка аптеки по email пользователя с ролью PHARMACY. */
    @Transactional(readOnly = true)
    public AdminDtos.PharmacyCard getMyPharmacy(String userEmail) {
        Long pharmacyId = getPharmacyIdForUser(userEmail);
        var ph = pharmacyRepository.findById(pharmacyId).orElseThrow(() -> new NotFoundException("Pharmacy not found"));
        return new AdminDtos.PharmacyCard(ph.getId(), ph.getName(), ph.getAddress(), ph.getPhone(),
                ph.getLatitude(), ph.getLongitude());
    }

    /**
     * Возвращает идентификатор аптеки, связанной с пользователем через {@link com.apteka.apteka.infrastructure.persistence.entity.PharmacyUserEntity}.
     */
    public Long getPharmacyIdForUser(String userEmail) {
        var user = userRepository.findByEmail(userEmail).orElseThrow(() -> new NotFoundException("User not found"));
        return pharmacyUserRepository.findByUser_Id(user.getId())
                .orElseThrow(() -> new BusinessException("User is not assigned to any pharmacy"))
                .getPharmacy().getId();
    }

    /** Заказы только для аптеки текущего пользователя. */
    @Transactional(readOnly = true)
    public com.apteka.apteka.api.dto.CatalogDtos.GenericPage<AdminDtos.OrderDetail> listOrdersForPharmacy(String userEmail, int page, int size) {
        Long pharmacyId = getPharmacyIdForUser(userEmail);
        var result = orderRepository.findByPharmacyIdOrderByCreatedAtDesc(pharmacyId, PageRequest.of(page, size));
        var content = result.getContent().stream().map(this::toOrderDetail).toList();
        return new com.apteka.apteka.api.dto.CatalogDtos.GenericPage<>(content, result.getTotalElements(), page, size);
    }

    /** Смена статуса заказа с проверкой принадлежности аптеке пользователя. */
    @Transactional
    public AdminDtos.OrderDetail updateOrderStatus(String userEmail, Long orderId, OrderStatus status) {
        Long pharmacyId = getPharmacyIdForUser(userEmail);
        var order = orderRepository.findById(orderId).orElseThrow(() -> new NotFoundException("Order not found"));
        if (!order.getPharmacy().getId().equals(pharmacyId)) {
            throw new BusinessException("Order does not belong to your pharmacy");
        }
        order.setStatus(status);
        orderRepository.save(order);
        return toOrderDetail(order);
    }

    /** Частичное обновление имени, адреса и телефона своей аптеки. */
    @Transactional
    public AdminDtos.PharmacyCard updateMyPharmacy(String userEmail, AdminDtos.PharmacyMyUpdate dto) {
        Long pharmacyId = getPharmacyIdForUser(userEmail);
        var ph = pharmacyRepository.findById(pharmacyId).orElseThrow(() -> new NotFoundException("Pharmacy not found"));
        if (dto.name() != null && !dto.name().isBlank()) ph.setName(dto.name());
        if (dto.address() != null && !dto.address().isBlank()) ph.setAddress(dto.address());
        if (dto.phone() != null && !dto.phone().isBlank()) ph.setPhone(dto.phone());
        pharmacyRepository.save(ph);
        return new AdminDtos.PharmacyCard(ph.getId(), ph.getName(), ph.getAddress(), ph.getPhone(),
                ph.getLatitude(), ph.getLongitude());
    }

    /** Маппинг заказа в DTO с данными аптеки и покупателя. */
    private AdminDtos.OrderDetail toOrderDetail(com.apteka.apteka.infrastructure.persistence.entity.OrderEntity o) {
        var ph = o.getPharmacy();
        var u = o.getUser();
        return new AdminDtos.OrderDetail(o.getId(), o.getOrderNumber(), ph.getId(), ph.getName(), ph.getAddress(),
                u.getId(), u.getEmail(), u.getFullName(), o.getPhone(), o.getDeliveryType(), o.getDeliveryAddress(), o.getStatus());
    }

    /** Полный список позиций склада аптеки (без пагинации). */
    @Transactional(readOnly = true)
    public List<StockItemEntity> listStockForPharmacy(String userEmail) {
        Long pharmacyId = getPharmacyIdForUser(userEmail);
        return stockItemRepository.findByPharmacyId(pharmacyId);
    }

    /** Склад аптеки постранично в виде карт атрибутов для JSON API. */
    @Transactional(readOnly = true)
    public com.apteka.apteka.api.dto.CatalogDtos.GenericPage<Map<String, Object>> listStockForPharmacyPaginated(String userEmail, int page, int size) {
        Long pharmacyId = getPharmacyIdForUser(userEmail);
        var result = stockItemRepository.findByPharmacyIdPaginated(pharmacyId, PageRequest.of(page, size));
        var content = result.getContent().stream()
                .map(s -> Map.<String, Object>of(
                        "id", s.getId(),
                        "drugId", s.getDrug().getId(),
                        "drugName", s.getDrug().getTradeName(),
                        "price", s.getPrice(),
                        "quantity", s.getQuantity()))
                .toList();
        return new com.apteka.apteka.api.dto.CatalogDtos.GenericPage<>(content, result.getTotalElements(), page, size);
    }

    /** Обновление цены и количества с проверкой принадлежности позиции аптеке. */
    @Transactional
    public StockItemEntity updateStockItem(String userEmail, Long stockItemId, AdminDtos.StockItemUpdate dto) {
        Long pharmacyId = getPharmacyIdForUser(userEmail);
        var stock = stockItemRepository.findById(stockItemId).orElseThrow(() -> new NotFoundException("Stock item not found"));
        if (!stock.getPharmacy().getId().equals(pharmacyId)) {
            throw new BusinessException("Stock item does not belong to your pharmacy");
        }
        stock.setPrice(dto.price());
        stock.setQuantity(dto.quantity());
        return stockItemRepository.save(stock);
    }

    /** Добавление новой позиции; запрещено дублирование пары аптека–препарат. */
    @Transactional
    public StockItemEntity addStockItem(String userEmail, AdminDtos.StockItemCreate dto) {
        Long pharmacyId = getPharmacyIdForUser(userEmail);
        if (stockItemRepository.findByPharmacyIdAndDrugId(pharmacyId, dto.drugId()).isPresent()) {
            throw new BusinessException("Препарат уже в остатках");
        }
        var drug = drugRepository.findById(dto.drugId()).orElseThrow(() -> new NotFoundException("Препарат не найден"));
        var pharmacy = pharmacyRepository.findById(pharmacyId).orElseThrow(() -> new NotFoundException("Аптека не найдена"));
        var stock = new StockItemEntity();
        stock.setPharmacy(pharmacy);
        stock.setDrug(drug);
        stock.setPrice(dto.price());
        stock.setQuantity(dto.quantity() != null && dto.quantity() > 0 ? dto.quantity() : 0);
        return stockItemRepository.save(stock);
    }
}
