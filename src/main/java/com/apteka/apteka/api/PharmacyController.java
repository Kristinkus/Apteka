package com.apteka.apteka.api;

import com.apteka.apteka.api.dto.AdminDtos;
import com.apteka.apteka.application.PharmacyService;
import com.apteka.apteka.domain.model.OrderStatus;
import com.apteka.apteka.infrastructure.persistence.entity.StockItemEntity;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API сотрудника аптеки: профиль аптеки, заказы, остатки и их изменение.
 */
@RestController
@RequestMapping("/api/v1/pharmacy")
@PreAuthorize("hasRole('PHARMACY')")
public class PharmacyController {
    /** Бизнес-логика привязки пользователя к аптеке и работы с заказами/складом. */
    private final PharmacyService pharmacyService;

    public PharmacyController(PharmacyService pharmacyService) {
        this.pharmacyService = pharmacyService;
    }

    /** Данные аптеки, к которой привязан текущий пользователь. */
    @GetMapping("/me")
    public AdminDtos.PharmacyCard getMyPharmacy(Principal principal) {
        return pharmacyService.getMyPharmacy(principal.getName());
    }

    /** Частичное обновление контактных данных аптеки (имя, адрес, телефон). */
    @PutMapping("/me")
    public AdminDtos.PharmacyCard updateMyPharmacy(Principal principal, @Valid @RequestBody AdminDtos.PharmacyMyUpdate dto) {
        return pharmacyService.updateMyPharmacy(principal.getName(), dto);
    }

    /** Заказы, относящиеся к аптеке текущего пользователя, с пагинацией. */
    @GetMapping("/orders")
    public com.apteka.apteka.api.dto.CatalogDtos.GenericPage<AdminDtos.OrderDetail> listOrders(Principal principal,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "0") int page,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "20") int size) {
        return pharmacyService.listOrdersForPharmacy(principal.getName(), page, size);
    }

    /** Смена статуса заказа (только если заказ принадлежит аптеке пользователя). */
    @PatchMapping("/orders/{id}/status")
    public AdminDtos.OrderDetail updateOrderStatus(Principal principal, @PathVariable Long id,
                                                   @Valid @RequestBody AdminDtos.OrderStatusUpdate dto) {
        return pharmacyService.updateOrderStatus(principal.getName(), id, dto.status());
    }

    /** Постраничный список позиций склада аптеки (идентификатор, препарат, цена, количество). */
    @GetMapping("/stock")
    public com.apteka.apteka.api.dto.CatalogDtos.GenericPage<Map<String, Object>> listStock(Principal principal,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "0") int page,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "20") int size) {
        return pharmacyService.listStockForPharmacyPaginated(principal.getName(), page, size);
    }

    /** Добавление новой позиции на склад (препарат не должен дублироваться в остатках аптеки). */
    @PostMapping("/stock")
    public Map<String, Object> addStock(Principal principal, @Valid @RequestBody AdminDtos.StockItemCreate dto) {
        StockItemEntity s = pharmacyService.addStockItem(principal.getName(), dto);
        return Map.of("id", s.getId(), "drugId", s.getDrug().getId(), "drugName", s.getDrug().getTradeName(), "price", s.getPrice(), "quantity", s.getQuantity());
    }

    /** Обновление цены и количества по идентификатору позиции склада. */
    @PatchMapping("/stock/{id}")
    public Map<String, Object> updateStock(Principal principal, @PathVariable Long id,
                                           @Valid @RequestBody AdminDtos.StockItemUpdate dto) {
        StockItemEntity s = pharmacyService.updateStockItem(principal.getName(), id, dto);
        return Map.of("id", s.getId(), "price", s.getPrice(), "quantity", s.getQuantity());
    }
}
