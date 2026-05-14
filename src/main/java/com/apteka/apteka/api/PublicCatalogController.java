package com.apteka.apteka.api;

import com.apteka.apteka.api.dto.CatalogDtos;
import com.apteka.apteka.api.dto.CompareQuery;
import com.apteka.apteka.application.CatalogService;
import com.apteka.apteka.application.SortValidationService;
import com.apteka.apteka.application.WeatherService;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Публичный API без авторизации: погода, поиск препаратов, детали, категории и сравнение цен по аптекам.
 */
@RestController
@RequestMapping("/api/v1/public")
public class PublicCatalogController {
    /** Каталог, поиск и сравнение. */
    private final CatalogService catalogService;
    /** Проверка допустимых значений сортировки при сравнении (цена/расстояние). */
    private final SortValidationService sortValidationService;
    /** Текущая погода (интеграция Open-Meteo). */
    private final WeatherService weatherService;

    public PublicCatalogController(CatalogService catalogService, SortValidationService sortValidationService, WeatherService weatherService) {
        this.catalogService = catalogService;
        this.sortValidationService = sortValidationService;
        this.weatherService = weatherService;
    }

    /** Агрегированные данные о текущей погоде для отображения на главной. */
    @GetMapping("/weather")
    public Map<String, Object> weather() {
        return weatherService.getCurrentWeather();
    }

    /** Поиск препаратов по строке и опционально по категории, с пагинацией. */
    @GetMapping("/drugs")
    public CatalogDtos.GenericPage<CatalogDtos.DrugCard> search(
            @RequestParam(defaultValue = "") String query,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return catalogService.search(query, categoryId, page, size);
    }

    /** Карточка препарата с категориями и признаком рецептурности. */
    @GetMapping("/drugs/{drugId}")
    public CatalogDtos.DrugDetail getDrug(@PathVariable Long drugId) {
        return catalogService.getDrugDetail(drugId);
    }

    /** Список категорий препаратов для фильтров. */
    @GetMapping("/categories")
    public java.util.List<CatalogDtos.CategoryItem> listCategories() {
        return catalogService.listCategories();
    }

    /**
     * Сравнение наличия и цен по аптекам для выбранного препарата; при передаче {@code lat}/{@code lon}
     * считается расстояние. Сортировка задаётся параметром {@code sort} (проверяется через {@link SortValidationService}).
     */
    @GetMapping("/drugs/{drugId}/compare")
    public java.util.List<CatalogDtos.CompareItem> compare(
            @PathVariable Long drugId,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lon,
            @RequestParam(defaultValue = "price") String sort) {
        var query = new CompareQuery(sort);
        sortValidationService.validate(query);
        return catalogService.compare(drugId, lat, lon, query.getSort());
    }
}
