package com.apteka.apteka.api;

import com.apteka.apteka.BaseIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Интеграционные тесты публичного каталога /public/drugs и связанных GET. */
@AutoConfigureMockMvc
class PublicCatalogControllerIntegrationTest extends BaseIntegrationTest {

    @Autowired MockMvc mvc;

    @Test
    @DisplayName("GET /public/drugs — поиск препаратов")
    void searchDrugs() throws Exception {
        mvc.perform(get("/api/v1/public/drugs")
                        .param("query", "парацетамол")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").isNumber())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20));
    }

    @Test
    @DisplayName("GET /public/categories — список категорий")
    void listCategories() throws Exception {
        mvc.perform(get("/api/v1/public/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @DisplayName("GET /public/drugs/{id}/compare — сравнение цен")
    void comparePrices() throws Exception {
        mvc.perform(get("/api/v1/public/drugs/999/compare")
                        .param("sort", "price"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }
}
