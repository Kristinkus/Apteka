package com.apteka.apteka.application;

import com.apteka.apteka.api.dto.AdminDtos;
import com.apteka.apteka.api.dto.CatalogDtos;
import com.apteka.apteka.domain.exception.NotFoundException;
import com.apteka.apteka.domain.model.DeliveryType;
import com.apteka.apteka.domain.model.OrderStatus;
import com.apteka.apteka.domain.model.RoleType;
import com.apteka.apteka.infrastructure.persistence.entity.DrugCategoryEntity;
import com.apteka.apteka.infrastructure.persistence.entity.DrugEntity;
import com.apteka.apteka.infrastructure.persistence.entity.OrderEntity;
import com.apteka.apteka.infrastructure.persistence.entity.PharmacyEntity;
import com.apteka.apteka.infrastructure.persistence.entity.PharmacyUserEntity;
import com.apteka.apteka.infrastructure.persistence.entity.UserEntity;
import com.apteka.apteka.infrastructure.persistence.repository.DrugCategoryRepository;
import com.apteka.apteka.infrastructure.persistence.repository.DrugRepository;
import com.apteka.apteka.infrastructure.persistence.repository.OrderRepository;
import com.apteka.apteka.infrastructure.persistence.repository.PharmacyRepository;
import com.apteka.apteka.infrastructure.persistence.repository.PharmacyUserRepository;
import com.apteka.apteka.infrastructure.persistence.repository.RoleRepository;
import com.apteka.apteka.infrastructure.persistence.repository.StockItemRepository;
import com.apteka.apteka.infrastructure.persistence.repository.UserRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Административные операции над препаратами, категориями, аптеками, пользователями и заказами; инвалидация кэша каталога.
 */
@Service
public class AdminService {
    private final DrugRepository drugRepository;
    private final DrugCategoryRepository drugCategoryRepository;
    private final PharmacyRepository pharmacyRepository;
    private final StockItemRepository stockItemRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final PharmacyUserRepository pharmacyUserRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminService(DrugRepository drugRepository, DrugCategoryRepository drugCategoryRepository,
                        PharmacyRepository pharmacyRepository, StockItemRepository stockItemRepository,
                        OrderRepository orderRepository, UserRepository userRepository,
                        PharmacyUserRepository pharmacyUserRepository, RoleRepository roleRepository,
                        PasswordEncoder passwordEncoder) {
        this.drugRepository = drugRepository;
        this.drugCategoryRepository = drugCategoryRepository;
        this.pharmacyRepository = pharmacyRepository;
        this.stockItemRepository = stockItemRepository;
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.pharmacyUserRepository = pharmacyUserRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** Создание препарата; сброс кэшей {@code drugs} и {@code search}. */
    @Transactional
    @CacheEvict(value = {"drugs", "search"}, allEntries = true)
    public CatalogDtos.DrugCard createDrug(AdminDtos.DrugCreate dto) {
        var e = new DrugEntity();
        e.setTradeName(dto.tradeName());
        e.setActiveIngredient(dto.activeIngredient());
        e.setForm(dto.form());
        e.setDosage(dto.dosage());
        e.setManufacturer(dto.manufacturer());
        e.setPrescriptionRequired(dto.prescriptionRequired());
        e.setDescription(dto.description() != null ? dto.description() : "");
        if (dto.categoryIds() != null && !dto.categoryIds().isEmpty()) {
            var cats = drugCategoryRepository.findAllById(dto.categoryIds());
            e.setCategories(new ArrayList<>(cats));
        }
        var saved = drugRepository.save(e);
        return toDrugCard(saved);
    }

    /** Обновление препарата; сброс кэшей каталога. */
    @Transactional
    @CacheEvict(value = {"drugs", "search"}, allEntries = true)
    public CatalogDtos.DrugCard updateDrug(Long id, AdminDtos.DrugUpdate dto) {
        var e = drugRepository.findByIdWithCategories(id).orElseThrow(() -> new NotFoundException("Drug not found"));
        e.setTradeName(dto.tradeName());
        e.setActiveIngredient(dto.activeIngredient());
        e.setForm(dto.form());
        e.setDosage(dto.dosage());
        e.setManufacturer(dto.manufacturer());
        e.setPrescriptionRequired(dto.prescriptionRequired());
        e.setDescription(dto.description() != null ? dto.description() : "");
        if (dto.categoryIds() != null) {
            var cats = dto.categoryIds().isEmpty() ? new ArrayList<DrugCategoryEntity>() : new ArrayList<>(drugCategoryRepository.findAllById(dto.categoryIds()));
            e.setCategories(cats);
        }
        drugRepository.save(e);
        return toDrugCard(e);
    }

    /** Маппинг сущности препарата в DTO карточки. */
    private CatalogDtos.DrugCard toDrugCard(DrugEntity d) {
        var cats = d.getCategories() != null ? d.getCategories().stream().map(DrugCategoryEntity::getName).toList() : List.<String>of();
        return new CatalogDtos.DrugCard(d.getId(), d.getTradeName(), d.getActiveIngredient(), d.getForm(), d.getDosage(),
                d.getManufacturer(), d.getDescription(), cats);
    }

    /** Удаление препарата; сброс кэшей каталога. */
    @Transactional
    @CacheEvict(value = {"drugs", "search"}, allEntries = true)
    public void deleteDrug(Long id) {
        if (!drugRepository.existsById(id)) throw new NotFoundException("Drug not found");
        drugRepository.deleteById(id);
    }

    /** Создание категории; сброс кэша {@code categories}. */
    @Transactional
    @CacheEvict(value = "categories", allEntries = true)
    public AdminDtos.CategoryItem createCategory(AdminDtos.CategoryCreate dto) {
        var e = new DrugCategoryEntity();
        e.setName(dto.name().trim());
        var saved = drugCategoryRepository.save(e);
        return new AdminDtos.CategoryItem(saved.getId(), saved.getName());
    }

    /** Список всех категорий по имени. */
    @Transactional(readOnly = true)
    public List<AdminDtos.CategoryItem> listCategories() {
        return drugCategoryRepository.findAllByOrderByNameAsc().stream()
                .map(c -> new AdminDtos.CategoryItem(c.getId(), c.getName()))
                .toList();
    }

    /** Создание аптеки без сотрудников. */
    @Transactional
    public AdminDtos.PharmacyCard createPharmacy(AdminDtos.PharmacyCreate dto) {
        var e = new PharmacyEntity();
        e.setName(dto.name());
        e.setAddress(dto.address());
        e.setPhone(dto.phone());
        e.setLatitude(dto.latitude());
        e.setLongitude(dto.longitude());
        var saved = pharmacyRepository.save(e);
        return toPharmacyCard(saved);
    }

    /**
     * Создание аптеки и пользователя-фармацевта: при существующем email снимается роль USER, назначается PHARMACY,
     * создаётся связь {@link PharmacyUserEntity}.
     */
    @Transactional
    public AdminDtos.PharmacyCard createPharmacyWithPharmacist(AdminDtos.PharmacyWithPharmacistCreate dto) {
        var ph = new PharmacyEntity();
        ph.setName(dto.name());
        ph.setAddress(dto.address());
        ph.setPhone(dto.phone());
        ph.setLatitude(dto.latitude());
        ph.setLongitude(dto.longitude());
        var savedPharmacy = pharmacyRepository.save(ph);

        var userOpt = userRepository.findByEmail(dto.pharmacistEmail());
        UserEntity user;
        if (userOpt.isPresent()) {
            user = userOpt.get();
            user.getRoles().removeIf(r -> r.getName() == RoleType.USER);
            user.setFullName(dto.pharmacistFullName());
            user.setPasswordHash(passwordEncoder.encode(dto.pharmacistPassword()));
        } else {
            user = new UserEntity();
            user.setEmail(dto.pharmacistEmail());
            user.setFullName(dto.pharmacistFullName());
            user.setPasswordHash(passwordEncoder.encode(dto.pharmacistPassword()));
        }
        var pharmacyRole = roleRepository.findByName(RoleType.PHARMACY).orElseThrow(() -> new NotFoundException("Role PHARMACY not found"));
        if (!user.getRoles().stream().anyMatch(r -> r.getName() == RoleType.PHARMACY)) {
            user.getRoles().add(pharmacyRole);
        }
        user = userRepository.save(user);

        var pu = new PharmacyUserEntity();
        pu.setUser(user);
        pu.setPharmacy(savedPharmacy);
        pharmacyUserRepository.save(pu);

        return toPharmacyCard(savedPharmacy);
    }

    /** Обновление реквизитов аптеки. */
    @Transactional
    public AdminDtos.PharmacyCard updatePharmacy(Long id, AdminDtos.PharmacyUpdate dto) {
        var e = pharmacyRepository.findById(id).orElseThrow(() -> new NotFoundException("Pharmacy not found"));
        e.setName(dto.name());
        e.setAddress(dto.address());
        e.setPhone(dto.phone());
        e.setLatitude(dto.latitude());
        e.setLongitude(dto.longitude());
        pharmacyRepository.save(e);
        return toPharmacyCard(e);
    }

    /** Удаление аптеки по идентификатору. */
    @Transactional
    public void deletePharmacy(Long id) {
        if (!pharmacyRepository.existsById(id)) throw new NotFoundException("Pharmacy not found");
        pharmacyRepository.deleteById(id);
    }

    /** Постраничный список препаратов с категориями. */
    @Transactional(readOnly = true)
    public CatalogDtos.GenericPage<CatalogDtos.DrugCard> listAllDrugs(int page, int size) {
        var result = drugRepository.findAllWithCategories(PageRequest.of(page, size));
        return new CatalogDtos.GenericPage<>(
                result.map(this::toDrugCard).toList(),
                result.getTotalElements(),
                page,
                size);
    }

    /** Постраничный список аптек. */
    @Transactional(readOnly = true)
    public CatalogDtos.GenericPage<AdminDtos.PharmacyCard> listAllPharmacies(int page, int size) {
        var result = pharmacyRepository.findAll(PageRequest.of(page, size));
        return new CatalogDtos.GenericPage<>(
                result.map(this::toPharmacyCard).toList(),
                result.getTotalElements(),
                page,
                size);
    }

    /** Все заказы в системе. */
    @Transactional(readOnly = true)
    public CatalogDtos.GenericPage<AdminDtos.OrderDetail> listAllOrders(int page, int size) {
        var result = orderRepository.findAll(PageRequest.of(page, size));
        return new CatalogDtos.GenericPage<>(
                result.map(this::toOrderDetail).toList(),
                result.getTotalElements(),
                page,
                size);
    }

    /** Пользователи с ролью USER. */
    @Transactional(readOnly = true)
    public CatalogDtos.GenericPage<AdminDtos.UserCard> listAllUsers(int page, int size) {
        var result = userRepository.findByRoles_Name(RoleType.USER, PageRequest.of(page, size));
        return new CatalogDtos.GenericPage<>(
                result.map(this::toUserCard).toList(),
                result.getTotalElements(),
                page,
                size);
    }

    /** Все связи фармацевт–аптека. */
    @Transactional(readOnly = true)
    public CatalogDtos.GenericPage<AdminDtos.PharmacistCard> listAllPharmacists(int page, int size) {
        var result = pharmacyUserRepository.findAll(PageRequest.of(page, size));
        var content = result.stream()
                .map(pu -> new AdminDtos.PharmacistCard(
                        pu.getUser().getId(),
                        pu.getUser().getEmail(),
                        pu.getUser().getFullName(),
                        pu.getPharmacy().getId(),
                        pu.getPharmacy().getName()))
                .toList();
        return new CatalogDtos.GenericPage<>(content, result.getTotalElements(), page, size);
    }

    /** Проекция пользователя в карточку админа. */
    private AdminDtos.UserCard toUserCard(UserEntity u) {
        var roles = u.getRoles().stream().map(r -> r.getName().name()).toList();
        return new AdminDtos.UserCard(u.getId(), u.getEmail(), u.getFullName(), roles);
    }

    /** Проекция аптеки в DTO карточки. */
    private AdminDtos.PharmacyCard toPharmacyCard(PharmacyEntity p) {
        return new AdminDtos.PharmacyCard(p.getId(), p.getName(), p.getAddress(), p.getPhone(),
                p.getLatitude(), p.getLongitude());
    }

    /** Смена статуса заказа администратором. */
    @Transactional
    public AdminDtos.OrderDetail updateOrderStatus(Long orderId, OrderStatus status) {
        var order = orderRepository.findById(orderId).orElseThrow(() -> new NotFoundException("Order not found"));
        order.setStatus(status);
        orderRepository.save(order);
        return toOrderDetail(order);
    }

    /** Детальное DTO заказа для админки. */
    private AdminDtos.OrderDetail toOrderDetail(OrderEntity o) {
        var ph = o.getPharmacy();
        var u = o.getUser();
        return new AdminDtos.OrderDetail(o.getId(), o.getOrderNumber(), ph.getId(), ph.getName(), ph.getAddress(),
                u.getId(), u.getEmail(), u.getFullName(), o.getPhone(), o.getDeliveryType(), o.getDeliveryAddress(), o.getStatus());
    }
}
