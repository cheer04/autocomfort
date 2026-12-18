package com.autocomfort.demo.catalog.service;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.autocomfort.demo.catalog.domain.Product;
import com.autocomfort.demo.catalog.domain.ProductInfo;
import com.autocomfort.demo.catalog.repository.CarRepository;
import com.autocomfort.demo.catalog.repository.ProductRepository;
import com.autocomfort.demo.common.BusinessRuleException;
import com.autocomfort.demo.common.NotFoundException;

/**
 * Публичный вход модуля catalog. Другие модули (stock, sales) узнают о товарах
 * только через него: названия, единицы, текущие цены (ADR-008).
 */
@Service
public class ProductService {

    private static final int SEARCH_LIMIT = 50;

    private final ProductRepository productRepository;
    private final CarRepository carRepository;

    public ProductService(ProductRepository productRepository, CarRepository carRepository) {
        this.productRepository = productRepository;
        this.carRepository = carRepository;
    }

    // ---------- чтение ----------

    public Product get(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Товар не найден: " + id));
    }

    public ProductInfo info(Long id) {
        ProductInfo info = describe(List.of(id)).get(id);
        if (info == null) {
            throw new NotFoundException("Товар не найден: " + id);
        }
        return info;
    }

    /** Товары для показа по id. Ключ — id товара; порядок — по артикулу. */
    public Map<Long, ProductInfo> describe(Collection<Long> ids) {
        Map<Long, ProductInfo> result = new LinkedHashMap<>();
        for (ProductInfo info : productRepository.findInfoByIds(ids)) {
            result.put(info.id(), info);
        }
        return result;
    }

    public List<ProductInfo> search(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        return productRepository.search(query.trim(), SEARCH_LIMIT);
    }

    public Optional<ProductInfo> findByBarcode(String barcode) {
        return productRepository.findByBarcode(barcode.trim())
                .map(product -> info(product.id()));
    }

    public List<ProductInfo> findCompatible(Long generationId) {
        return productRepository.findByGeneration(generationId);
    }

    public Map<Long, BigDecimal> currentPrices(Collection<Long> ids) {
        return productRepository.currentPrices(ids);
    }

    public List<Long> compatibleGenerationIds(Long productId) {
        return carRepository.compatibleGenerationIds(productId);
    }

    public List<String> compatibilityLabels(Long productId) {
        return carRepository.compatibilityLabels(productId);
    }

    // ---------- изменение (UC-05, только товаровед) ----------

    @PreAuthorize("hasRole('STOREKEEPER')")
    @Transactional
    public Long create(ProductCommand command) {
        Product product = toProduct(null, command);
        checkUnique(product);
        Long id;
        try {
            id = productRepository.insert(product);
        } catch (DuplicateKeyException e) {
            // Кто-то успел сохранить такой же артикул между проверкой и INSERT.
            throw new DuplicateProductException("Артикул или штрихкод уже занят другим товаром");
        }
        carRepository.replaceCompatibility(id, safe(command.generationIds()));
        return id;
    }

    @PreAuthorize("hasRole('STOREKEEPER')")
    @Transactional
    public void update(Long id, ProductCommand command) {
        get(id); // 404, если товара нет
        Product product = toProduct(id, command);
        checkUnique(product);
        try {
            productRepository.update(product);
        } catch (DuplicateKeyException e) {
            throw new DuplicateProductException("Артикул или штрихкод уже занят другим товаром");
        }
        carRepository.replaceCompatibility(id, safe(command.generationIds()));
    }

    private Product toProduct(Long id, ProductCommand c) {
        if (isBlank(c.article())) {
            throw new BusinessRuleException("Укажите артикул");
        }
        if (isBlank(c.name())) {
            throw new BusinessRuleException("Укажите название");
        }
        if (c.categoryId() == null || c.brandId() == null || c.unitId() == null) {
            throw new BusinessRuleException("Выберите категорию, бренд и единицу измерения");
        }
        if (c.retailPrice() == null || c.retailPrice().signum() <= 0) {
            throw new BusinessRuleException("Цена должна быть больше нуля");
        }
        String barcode = isBlank(c.barcode()) ? null : c.barcode().trim();
        return new Product(id, c.article().trim(), c.name().trim(), barcode,
                c.categoryId(), c.brandId(), c.unitId(), c.retailPrice());
    }

    /** П8. Проверяем заранее, чтобы показать понятное сообщение; UNIQUE в БД — страховка. */
    private void checkUnique(Product product) {
        productRepository.findByArticle(product.article())
                .filter(other -> !other.id().equals(product.id()))
                .ifPresent(other -> {
                    throw new DuplicateProductException(
                            "Артикул " + product.article() + " уже есть у товара «" + other.name() + "»");
                });
        if (product.barcode() != null) {
            productRepository.findByBarcode(product.barcode())
                    .filter(other -> !other.id().equals(product.id()))
                    .ifPresent(other -> {
                        throw new DuplicateProductException(
                                "Штрихкод " + product.barcode() + " уже есть у товара «" + other.name() + "»");
                    });
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static List<Long> safe(List<Long> ids) {
        return ids == null ? List.of() : ids.stream().distinct().toList();
    }
}
