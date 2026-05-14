package com.apteka.apteka.application;

import com.apteka.apteka.api.dto.AdminDtos;
import com.apteka.apteka.domain.exception.BusinessException;
import com.apteka.apteka.domain.exception.NotFoundException;
import com.apteka.apteka.domain.model.OrderStatus;
import com.apteka.apteka.infrastructure.persistence.entity.*;
import com.apteka.apteka.infrastructure.persistence.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Модульные тесты PharmacyService: остатки, статусы заказов аптеки. */
@ExtendWith(MockitoExtension.class)
class PharmacyServiceTest {

    @Mock PharmacyUserRepository pharmacyUserRepository;
    @Mock PharmacyRepository pharmacyRepository;
    @Mock UserRepository userRepository;
    @Mock OrderRepository orderRepository;
    @Mock StockItemRepository stockItemRepository;
    @Mock DrugRepository drugRepository;

    PharmacyService pharmacyService;

    UserEntity user;
    PharmacyEntity pharmacy;
    PharmacyUserEntity pharmacyUser;

    @BeforeEach
    void setUp() {
        pharmacyService = new PharmacyService(pharmacyUserRepository, pharmacyRepository, userRepository,
                orderRepository, stockItemRepository, drugRepository);
        user = new UserEntity();
        user.setId(1L);
        user.setEmail("pharmacy@test.com");
        pharmacy = new PharmacyEntity();
        pharmacy.setId(10L);
        pharmacy.setName("Аптека №1");
        pharmacyUser = new PharmacyUserEntity();
        pharmacyUser.setUser(user);
        pharmacyUser.setPharmacy(pharmacy);
    }

    @Test
    @DisplayName("getMyPharmacy: возвращает карточку аптеки")
    void getMyPharmacy_success() {
        when(userRepository.findByEmail("pharmacy@test.com")).thenReturn(Optional.of(user));
        when(pharmacyUserRepository.findByUser_Id(1L)).thenReturn(Optional.of(pharmacyUser));
        when(pharmacyRepository.findById(10L)).thenReturn(Optional.of(pharmacy));

        var result = pharmacyService.getMyPharmacy("pharmacy@test.com");

        assertThat(result.id()).isEqualTo(10L);
        assertThat(result.name()).isEqualTo("Аптека №1");
    }

    @Test
    @DisplayName("getPharmacyIdForUser: пользователь не привязан к аптеке")
    void getPharmacyIdForUser_notAssigned() {
        when(userRepository.findByEmail("orphan@test.com")).thenReturn(Optional.of(user));
        when(pharmacyUserRepository.findByUser_Id(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> pharmacyService.getPharmacyIdForUser("orphan@test.com"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("not assigned to any pharmacy");
    }

    @Test
    @DisplayName("addStockItem: препарат уже в остатках")
    void addStockItem_alreadyExists() {
        when(userRepository.findByEmail("pharmacy@test.com")).thenReturn(Optional.of(user));
        when(pharmacyUserRepository.findByUser_Id(1L)).thenReturn(Optional.of(pharmacyUser));
        var existing = new StockItemEntity();
        when(stockItemRepository.findByPharmacyIdAndDrugId(10L, 5L)).thenReturn(Optional.of(existing));

        var dto = new AdminDtos.StockItemCreate(5L, BigDecimal.valueOf(10.5), 100);

        assertThatThrownBy(() -> pharmacyService.addStockItem("pharmacy@test.com", dto))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Препарат уже в остатках");
    }

    @Test
    @DisplayName("addStockItem: успешное добавление")
    void addStockItem_success() {
        when(userRepository.findByEmail("pharmacy@test.com")).thenReturn(Optional.of(user));
        when(pharmacyUserRepository.findByUser_Id(1L)).thenReturn(Optional.of(pharmacyUser));
        when(stockItemRepository.findByPharmacyIdAndDrugId(10L, 5L)).thenReturn(Optional.empty());
        var drug = new DrugEntity();
        drug.setId(5L);
        drug.setTradeName("Парацетамол");
        when(drugRepository.findById(5L)).thenReturn(Optional.of(drug));
        when(pharmacyRepository.findById(10L)).thenReturn(Optional.of(pharmacy));
        when(stockItemRepository.save(any(StockItemEntity.class))).thenAnswer(inv -> {
            StockItemEntity s = inv.getArgument(0);
            s.setId(100L);
            return s;
        });

        var dto = new AdminDtos.StockItemCreate(5L, BigDecimal.valueOf(10.5), 100);
        var result = pharmacyService.addStockItem("pharmacy@test.com", dto);

        assertThat(result.getId()).isEqualTo(100L);
        assertThat(result.getDrug().getTradeName()).isEqualTo("Парацетамол");
        assertThat(result.getPrice()).isEqualByComparingTo(BigDecimal.valueOf(10.5));
        assertThat(result.getQuantity()).isEqualTo(100);
    }

    @Test
    @DisplayName("updateOrderStatus: заказ не принадлежит аптеке")
    void updateOrderStatus_wrongPharmacy() {
        when(userRepository.findByEmail("pharmacy@test.com")).thenReturn(Optional.of(user));
        when(pharmacyUserRepository.findByUser_Id(1L)).thenReturn(Optional.of(pharmacyUser));
        var order = new OrderEntity();
        var otherPharmacy = new PharmacyEntity();
        otherPharmacy.setId(99L);
        order.setPharmacy(otherPharmacy);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> pharmacyService.updateOrderStatus("pharmacy@test.com", 1L, OrderStatus.COMPLETED))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Order does not belong to your pharmacy");
    }
}
