package com.apteka.apteka.api;

import com.apteka.apteka.api.dto.CatalogDtos;
import com.apteka.apteka.application.CatalogService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API покупателя: оформление заказов и просмотр своих заказов (роли USER или ADMIN).
 */
@RestController
@RequestMapping("/api/v1/user")
public class UserController {
    /** Каталог и заказы (создание заказа привязано к каталогу и остаткам). */
    private final CatalogService catalogService;

    public UserController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    /** Создание заказа от имени текущего пользователя (email из {@link Principal}). */
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    @PostMapping("/orders")
    public CatalogDtos.OrderCard createOrder(@Valid @RequestBody CatalogDtos.CreateOrderRequest request, Principal principal) {
        return catalogService.createOrder(principal.getName(), request);
    }

    /** Постраничный список заказов текущего пользователя. */
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    @GetMapping("/orders")
    public CatalogDtos.GenericPage<CatalogDtos.OrderCard> orders(Principal principal,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "0") int page,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "20") int size) {
        return catalogService.myOrders(principal.getName(), page, size);
    }

}
