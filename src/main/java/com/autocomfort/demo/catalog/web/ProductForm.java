package com.autocomfort.demo.catalog.web;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import com.autocomfort.demo.catalog.domain.Product;
import com.autocomfort.demo.catalog.service.ProductCommand;

/**
 * Поля HTML-формы карточки товара. Это обычный класс с геттерами и сеттерами,
 * а не record: Spring заполняет форму через сеттеры, а при ошибке шаблон
 * показывает введённые значения обратно.
 */
public class ProductForm {

    private String article;
    private String name;
    private String barcode;
    private Long categoryId;
    private Long brandId;
    private Long unitId;
    private BigDecimal retailPrice;
    private List<Long> generationIds = new ArrayList<>();

    public static ProductForm from(Product p, List<Long> generationIds) {
        ProductForm f = new ProductForm();
        f.article = p.article();
        f.name = p.name();
        f.barcode = p.barcode();
        f.categoryId = p.categoryId();
        f.brandId = p.brandId();
        f.unitId = p.unitId();
        f.retailPrice = p.retailPrice();
        f.generationIds = new ArrayList<>(generationIds);
        return f;
    }

    public ProductCommand toCommand() {
        return new ProductCommand(article, name, barcode, categoryId, brandId, unitId, retailPrice,
                generationIds == null ? List.of() : List.copyOf(generationIds));
    }

    public String getArticle() { return article; }
    public void setArticle(String article) { this.article = article; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getBarcode() { return barcode; }
    public void setBarcode(String barcode) { this.barcode = barcode; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public Long getBrandId() { return brandId; }
    public void setBrandId(Long brandId) { this.brandId = brandId; }
    public Long getUnitId() { return unitId; }
    public void setUnitId(Long unitId) { this.unitId = unitId; }
    public BigDecimal getRetailPrice() { return retailPrice; }
    public void setRetailPrice(BigDecimal retailPrice) { this.retailPrice = retailPrice; }
    public List<Long> getGenerationIds() { return generationIds; }
    public void setGenerationIds(List<Long> generationIds) { this.generationIds = generationIds; }
}
