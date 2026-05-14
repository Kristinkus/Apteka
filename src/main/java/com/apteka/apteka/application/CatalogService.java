package com.apteka.apteka.application;

import com.apteka.apteka.api.dto.CatalogDtos;
import com.apteka.apteka.application.compare.CompareStrategyFactory;
import com.apteka.apteka.domain.exception.BusinessException;
import com.apteka.apteka.domain.exception.NotFoundException;
import com.apteka.apteka.domain.model.DeliveryType;
import com.apteka.apteka.domain.model.OrderStatus;
import com.apteka.apteka.infrastructure.persistence.entity.OrderEntity;
import com.apteka.apteka.infrastructure.persistence.entity.OrderItemEntity;
import com.apteka.apteka.infrastructure.persistence.repository.DrugCategoryRepository;
import com.apteka.apteka.infrastructure.persistence.repository.DrugRepository;
import com.apteka.apteka.infrastructure.persistence.repository.OrderItemRepository;
import com.apteka.apteka.infrastructure.persistence.repository.OrderRepository;
import com.apteka.apteka.infrastructure.persistence.repository.StockItemRepository;
import com.apteka.apteka.infrastructure.persistence.repository.UserRepository;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Каталог препаратов, сравнение предложений аптек, оформление заказов и список заказов пользователя.
 */
@Service
public class CatalogService {
    private final DrugRepository drugRepository;
    private final DrugCategoryRepository drugCategoryRepository;
    private final StockItemRepository stockItemRepository;
    /** Выбор стратегии сортировки при сравнении (цена или расстояние). */
    private final CompareStrategyFactory strategyFactory;
    private final GeoService geoService;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    /** Публикация события после успешного создания заказа (например, для логирования). */
    private final ApplicationEventPublisher eventPublisher;

    public CatalogService(
            DrugRepository drugRepository,
            DrugCategoryRepository drugCategoryRepository,
            StockItemRepository stockItemRepository,
            CompareStrategyFactory strategyFactory,
            GeoService geoService,
            UserRepository userRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            ApplicationEventPublisher eventPublisher) {
        this.drugRepository = drugRepository;
        this.drugCategoryRepository = drugCategoryRepository;
        this.stockItemRepository = stockItemRepository;
        this.strategyFactory = strategyFactory;
        this.geoService = geoService;
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.eventPublisher = eventPublisher;
    }

    /** Поиск препаратов по строке; при {@code categoryId} — фильтр по категории. */
    @Transactional(readOnly = true)
    public CatalogDtos.GenericPage<CatalogDtos.DrugCard> search(String query, Long categoryId, int page, int size) {
        var pageable = PageRequest.of(page, size);
        var q = query != null ? query : "";
        var result = categoryId != null
                ? drugRepository.findByCategoryAndQuery(categoryId, q, pageable)
                : drugRepository.findByTradeNameOrIngredientWithCategories(q, pageable);
        return new CatalogDtos.GenericPage<>(
                result.map(this::toDrugCard).toList(),
                result.getTotalElements(),
                page,
                size);
    }

    /** Детальная информация о препарате с категориями. */
    @Transactional(readOnly = true)
    public CatalogDtos.DrugDetail getDrugDetail(Long drugId) {
        var d = drugRepository.findByIdWithCategories(drugId).orElseThrow(() -> new NotFoundException("Drug not found"));
        var cats = d.getCategories() != null ? d.getCategories().stream().map(c -> c.getName()).toList() : java.util.List.<String>of();
        return new CatalogDtos.DrugDetail(
                d.getId(), d.getTradeName(), d.getActiveIngredient(), d.getForm(), d.getDosage(), d.getManufacturer(),
                d.getDescription(), cats, d.isPrescriptionRequired());
    }

    /** Список категорий, отсортированный по имени. */
    @Transactional(readOnly = true)
    public List<CatalogDtos.CategoryItem> listCategories() {
        return drugCategoryRepository.findAllByOrderByNameAsc().stream()
                .map(c -> new CatalogDtos.CategoryItem(c.getId(), c.getName()))
                .toList();
    }

    /** Проекция сущности препарата в DTO карточки. */
    private CatalogDtos.DrugCard toDrugCard(com.apteka.apteka.infrastructure.persistence.entity.DrugEntity d) {
        var cats = d.getCategories() != null ? d.getCategories().stream().map(c -> c.getName()).toList() : java.util.List.<String>of();
        return new CatalogDtos.DrugCard(d.getId(), d.getTradeName(), d.getActiveIngredient(), d.getForm(), d.getDosage(),
                d.getManufacturer(), d.getDescription(), cats);
    }

    /**
     * Доступные предложения по препарату с ценой и расстоянием (если заданы координаты пользователя);
     * сортировка согласно {@code sort}.
     */
    @Transactional(readOnly = true)
    public List<CatalogDtos.CompareItem> compare(Long drugId, Double userLat, Double userLon, String sort) {
        var items = stockItemRepository.findAvailableByDrugId(drugId).stream()
                .map(s -> {
                    Double distance = null;
                    if (userLat != null && userLon != null) {
                        distance = geoService.distance(userLat, userLon, s.getPharmacy().getLatitude(), s.getPharmacy().getLongitude())
                                .distanceKm();
                    }
                    Double distRounded = distance != null ? Math.round(distance * 10.0) / 10.0 : null;
                    return new CatalogDtos.CompareItem(
                            s.getId(),
                            s.getPharmacy().getId(),
                            s.getPharmacy().getName(),
                            s.getPharmacy().getAddress(),
                            s.getPrice(),
                            s.getQuantity(),
                            distRounded,
                            s.getPharmacy().getLatitude(),
                            s.getPharmacy().getLongitude());
                })
                .toList();
        return strategyFactory.get(sort).sort(items);
    }

    /**
     * Создание заказа: проверка остатка, адреса при доставке, уменьшение количества на складе,
     * публикация {@link OrderCreatedEvent}.
     */
    @Transactional
    public CatalogDtos.OrderCard createOrder(String userEmail, CatalogDtos.CreateOrderRequest request) {
        var user = userRepository.findByEmail(userEmail).orElseThrow(() -> new NotFoundException("User not found"));
        var stock = stockItemRepository.findById(request.stockItemId()).orElseThrow(() -> new NotFoundException("Stock item not found"));
        if (stock.getQuantity() < request.quantity()) throw new BusinessException("Not enough stock");
        if (request.deliveryType() == DeliveryType.DELIVERY && (request.deliveryAddress() == null || request.deliveryAddress().isBlank())) {
            throw new BusinessException("Укажите адрес доставки");
        }

        stock.setQuantity(stock.getQuantity() - request.quantity());
        var order = new OrderEntity();
        order.setUser(user);
        order.setPharmacy(stock.getPharmacy());
        order.setStatus(OrderStatus.CREATED);
        order.setOrderNumber(generateOrderNumber());
        order.setPhone(request.phone());
        order.setDeliveryType(request.deliveryType());
        order.setDeliveryAddress(request.deliveryType() == DeliveryType.DELIVERY ? request.deliveryAddress() : null);
        var savedOrder = orderRepository.save(order);

        var orderItem = new OrderItemEntity();
        orderItem.setOrder(savedOrder);
        orderItem.setStockItem(stock);
        orderItem.setQuantity(request.quantity());
        orderItem.setItemPrice(stock.getPrice());
        orderItemRepository.save(orderItem);
        eventPublisher.publishEvent(new OrderCreatedEvent(savedOrder.getId(), userEmail));

        var ph = stock.getPharmacy();
        return new CatalogDtos.OrderCard(savedOrder.getId(), savedOrder.getOrderNumber(), ph.getName(), ph.getAddress(),
                ph.getPhone(), savedOrder.getPhone(), savedOrder.getDeliveryType(), savedOrder.getDeliveryAddress(), savedOrder.getStatus());
    }

    /** История заказов пользователя по email, с пагинацией. */
    @Transactional(readOnly = true)
    public CatalogDtos.GenericPage<CatalogDtos.OrderCard> myOrders(String userEmail, int page, int size) {
        var user = userRepository.findByEmail(userEmail).orElseThrow(() -> new NotFoundException("User not found"));
        var result = orderRepository.findByUserIdOrderByCreatedAtDesc(user.getId(), org.springframework.data.domain.PageRequest.of(page, size));
        var content = result.getContent().stream()
                .map(o -> {
                    var ph = o.getPharmacy();
                    return new CatalogDtos.OrderCard(o.getId(), o.getOrderNumber(), ph.getName(), ph.getAddress(),
                            ph.getPhone(), o.getPhone(), o.getDeliveryType(), o.getDeliveryAddress(), o.getStatus());
                })
                .toList();
        return new CatalogDtos.GenericPage<>(content, result.getTotalElements(), page, size);
    }

    /** Генерация человекочитаемого номера заказа вида ORD-YYYYMMDD-xxxxx. */
    private static String generateOrderNumber() {
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        SecureRandom r = new SecureRandom();
        int rand = 10000 + r.nextInt(90000);
        return "ORD-" + date + "-" + rand;
    }
}
