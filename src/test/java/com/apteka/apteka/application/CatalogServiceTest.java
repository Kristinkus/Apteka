package com.apteka.apteka.application;

import com.apteka.apteka.api.dto.CatalogDtos;
import com.apteka.apteka.application.compare.CompareStrategy;
import com.apteka.apteka.application.compare.CompareStrategyFactory;
import com.apteka.apteka.domain.exception.BusinessException;
import com.apteka.apteka.domain.exception.NotFoundException;
import com.apteka.apteka.domain.model.DeliveryType;
import com.apteka.apteka.infrastructure.persistence.entity.*;
import com.apteka.apteka.infrastructure.persistence.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Модульные тесты CatalogService: поиск, сравнение, создание заказа. */
@ExtendWith(MockitoExtension.class)
class CatalogServiceTest {

    @Mock DrugRepository drugRepository;
    @Mock DrugCategoryRepository drugCategoryRepository;
    @Mock StockItemRepository stockItemRepository;
    @Mock CompareStrategyFactory strategyFactory;
    @Mock GeoService geoService;
    @Mock UserRepository userRepository;
    @Mock OrderRepository orderRepository;
    @Mock OrderItemRepository orderItemRepository;
    @Mock ApplicationEventPublisher eventPublisher;

    CatalogService catalogService;

    DrugEntity drug;
    UserEntity user;
    StockItemEntity stockItem;
    PharmacyEntity pharmacy;

    @BeforeEach
    void setUp() {
        catalogService = new CatalogService(drugRepository, drugCategoryRepository, stockItemRepository,
                strategyFactory, geoService, userRepository, orderRepository, orderItemRepository, eventPublisher);
        drug = new DrugEntity();
        drug.setId(1L);
        drug.setTradeName("Парацетамол");
        drug.setActiveIngredient("Парацетамол");
        drug.setForm("таблетки");
        drug.setDosage("500мг");
        drug.setManufacturer("ООО Фарм");
        drug.setPrescriptionRequired(false);
        user = new UserEntity();
        user.setId(10L);
        user.setEmail("user@test.com");
        pharmacy = new PharmacyEntity();
        pharmacy.setId(5L);
        pharmacy.setName("Аптека");
        pharmacy.setAddress("ул. Тестовая 1");
        stockItem = new StockItemEntity();
        stockItem.setId(100L);
        stockItem.setDrug(drug);
        stockItem.setPharmacy(pharmacy);
        stockItem.setPrice(BigDecimal.valueOf(15.5));
        stockItem.setQuantity(50);
    }

    @Test
    @DisplayName("getDrugDetail: препарат не найден")
    void getDrugDetail_notFound() {
        when(drugRepository.findByIdWithCategories(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> catalogService.getDrugDetail(999L))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Drug not found");
    }

    @Test
    @DisplayName("createOrder: недостаточно на складе")
    void createOrder_notEnoughStock() {
        when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.of(user));
        when(stockItemRepository.findById(100L)).thenReturn(Optional.of(stockItem));
        stockItem.setQuantity(2);

        var request = new CatalogDtos.CreateOrderRequest(100L, 10, "375291234567",
                DeliveryType.PICKUP, null);

        assertThatThrownBy(() -> catalogService.createOrder("user@test.com", request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Not enough stock");
    }

    @Test
    @DisplayName("createOrder: доставка без адреса")
    void createOrder_deliveryWithoutAddress() {
        when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.of(user));
        when(stockItemRepository.findById(100L)).thenReturn(Optional.of(stockItem));

        var request = new CatalogDtos.CreateOrderRequest(100L, 1, "375291234567",
                DeliveryType.DELIVERY, "");

        assertThatThrownBy(() -> catalogService.createOrder("user@test.com", request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("адрес доставки");
    }

    @Test
    @DisplayName("compare: сортировка по стратегии")
    void compare_usesStrategy() {
        when(stockItemRepository.findAvailableByDrugId(1L)).thenReturn(List.of(stockItem));
        var strategy = mock(CompareStrategy.class);
        when(strategyFactory.get("price")).thenReturn(strategy);
        when(strategy.sort(any())).thenAnswer(inv -> inv.getArgument(0));

        var result = catalogService.compare(1L, 53.9, 27.5, "price");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).pharmacyName()).isEqualTo("Аптека");
        verify(strategyFactory).get("price");
    }
}
