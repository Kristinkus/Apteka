package com.apteka.apteka.api;

import com.apteka.apteka.api.dto.AdminDtos;
import com.apteka.apteka.api.dto.CatalogDtos;
import com.apteka.apteka.application.AdminService;
import com.apteka.apteka.domain.model.OrderStatus;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Административный API: препараты, категории, аптеки, пользователи, фармацевты и заказы.
 */
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    /** Сервис операций администратора над моделью данных. */
    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    /** Создание препарата и привязка к категориям. */
    @PostMapping("/drugs")
    public CatalogDtos.DrugCard createDrug(@Valid @RequestBody AdminDtos.DrugCreate dto) {
        return adminService.createDrug(dto);
    }

    /** Полное обновление данных препарата по идентификатору. */
    @PutMapping("/drugs/{id}")
    public CatalogDtos.DrugCard updateDrug(@PathVariable Long id, @Valid @RequestBody AdminDtos.DrugUpdate dto) {
        return adminService.updateDrug(id, dto);
    }

    /** Удаление препарата с каскадом по зависимостям на уровне БД/репозитория. */
    @DeleteMapping("/drugs/{id}")
    public void deleteDrug(@PathVariable Long id) {
        adminService.deleteDrug(id);
    }

    /** Создание аптеки без привязки фармацевта. */
    @PostMapping("/pharmacies")
    public AdminDtos.PharmacyCard createPharmacy(@Valid @RequestBody AdminDtos.PharmacyCreate dto) {
        return adminService.createPharmacy(dto);
    }

    /** Создание аптеки и учётной записи фармацевта с ролью PHARMACY и связью PharmacyUser. */
    @PostMapping("/pharmacies-with-pharmacist")
    public AdminDtos.PharmacyCard createPharmacyWithPharmacist(@Valid @RequestBody AdminDtos.PharmacyWithPharmacistCreate dto) {
        return adminService.createPharmacyWithPharmacist(dto);
    }

    /** Обновление реквизитов и координат аптеки. */
    @PutMapping("/pharmacies/{id}")
    public AdminDtos.PharmacyCard updatePharmacy(@PathVariable Long id, @Valid @RequestBody AdminDtos.PharmacyUpdate dto) {
        return adminService.updatePharmacy(id, dto);
    }

    /** Удаление аптеки по идентификатору. */
    @DeleteMapping("/pharmacies/{id}")
    public void deletePharmacy(@PathVariable Long id) {
        adminService.deletePharmacy(id);
    }

    /** Постраничный список всех препаратов в системе. */
    @GetMapping("/drugs")
    public CatalogDtos.GenericPage<CatalogDtos.DrugCard> listDrugs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return adminService.listAllDrugs(page, size);
    }

    /** Постраничный список аптек. */
    @GetMapping("/pharmacies")
    public CatalogDtos.GenericPage<AdminDtos.PharmacyCard> listPharmacies(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return adminService.listAllPharmacies(page, size);
    }

    /** Пользователи с ролью USER (покупатели). */
    @GetMapping("/users")
    public CatalogDtos.GenericPage<AdminDtos.UserCard> listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return adminService.listAllUsers(page, size);
    }

    /** Пользователи, привязанные к аптекам как фармацевты. */
    @GetMapping("/pharmacists")
    public CatalogDtos.GenericPage<AdminDtos.PharmacistCard> listPharmacists(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return adminService.listAllPharmacists(page, size);
    }

    /** Все заказы в системе с пагинацией. */
    @GetMapping("/orders")
    public CatalogDtos.GenericPage<AdminDtos.OrderDetail> listAllOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return adminService.listAllOrders(page, size);
    }

    /** Смена статуса заказа администратором (глобально, без ограничения аптекой). */
    @PatchMapping("/orders/{id}/status")
    public AdminDtos.OrderDetail updateOrderStatus(@PathVariable Long id, @Valid @RequestBody AdminDtos.OrderStatusUpdate dto) {
        return adminService.updateOrderStatus(id, dto.status());
    }

    /** Создание категории препаратов. */
    @PostMapping("/categories")
    public AdminDtos.CategoryItem createCategory(@Valid @RequestBody AdminDtos.CategoryCreate dto) {
        return adminService.createCategory(dto);
    }

    /** Полный список категорий для админ-интерфейса. */
    @GetMapping("/categories")
    public java.util.List<AdminDtos.CategoryItem> listCategories() {
        return adminService.listCategories();
    }
}
