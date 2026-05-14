package com.apteka.apteka.infrastructure.persistence.repository;

import com.apteka.apteka.infrastructure.persistence.entity.DrugCategoryEntity;
import com.apteka.apteka.infrastructure.persistence.entity.DrugEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Срез JPA: DrugRepository против реального PostgreSQL в Testcontainers. */
@DataJpaTest
@Testcontainers
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@org.springframework.test.context.TestPropertySource(properties = {"spring.jpa.hibernate.ddl-auto=create-drop", "spring.liquibase.enabled=false"})
class DrugRepositoryDataJpaTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("apteka")
            .withUsername("apteka")
            .withPassword("apteka");

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    DrugRepository drugRepository;

    @Autowired
    DrugCategoryRepository drugCategoryRepository;

    @Test
    @DisplayName("findByTradeNameOrIngredientWithCategories — поиск по названию")
    void findByTradeNameOrIngredient() {
        var cat = new DrugCategoryEntity();
        cat.setName("Жаропонижающие");
        cat = drugCategoryRepository.save(cat);

        var drug = new DrugEntity();
        drug.setTradeName("Парацетамол");
        drug.setActiveIngredient("Парацетамол");
        drug.setForm("таблетки");
        drug.setDosage("500мг");
        drug.setManufacturer("Тест");
        drug.setPrescriptionRequired(false);
        drug.setCategories(List.of(cat));
        drugRepository.save(drug);

        var result = drugRepository.findByTradeNameOrIngredientWithCategories("парацетамол", PageRequest.of(0, 10));
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getTradeName()).isEqualTo("Парацетамол");
    }
}
