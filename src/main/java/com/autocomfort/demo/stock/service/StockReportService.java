package com.autocomfort.demo.stock.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import com.autocomfort.demo.catalog.domain.ProductInfo;
import com.autocomfort.demo.catalog.service.ProductService;
import com.autocomfort.demo.stock.domain.MovementRow;
import com.autocomfort.demo.stock.repository.StockRepository;

/** Отчёты по складу: журнал движений товара (UC-09) и остатки на дату (UC-10). */
@Service
public class StockReportService {

    private final StockRepository stockRepository;
    private final ProductService productService;

    public StockReportService(StockRepository stockRepository, ProductService productService) {
        this.stockRepository = stockRepository;
        this.productService = productService;
    }

    public record BalanceRow(
            Long productId,
            String article,
            String name,
            String categoryName,
            String unitCode,
            BigDecimal quantity,
            BigDecimal retailPrice,
            BigDecimal retailValue
    ) {
    }

    public record BalanceReport(LocalDate date, List<BalanceRow> rows, BigDecimal totalValue) {
    }

    @PreAuthorize("hasAnyRole('STOREKEEPER', 'MANAGER')")
    public List<MovementRow> movements(Long productId) {
        productService.get(productId); // 404, если товара нет
        return stockRepository.movementsOf(productId);
    }

    /**
     * Остатки на конец дня. Считаются по журналу движений, а не по stock_balance:
     * stock_balance знает только «сейчас», а журнал — всю историю (ADR-009).
     * Товары с нулевым остатком не показываем.
     */
    @PreAuthorize("hasAnyRole('STOREKEEPER', 'MANAGER')")
    public BalanceReport balancesOn(LocalDate date) {
        Map<Long, BigDecimal> balances = stockRepository.balancesOn(date);
        Map<Long, ProductInfo> products = productService.describe(balances.keySet());
        List<BalanceRow> rows = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (ProductInfo p : products.values()) { // уже по артикулу
            BigDecimal qty = balances.get(p.id());
            if (qty.signum() == 0) {
                continue;
            }
            BigDecimal value = qty.multiply(p.retailPrice()).setScale(2, RoundingMode.HALF_UP);
            total = total.add(value);
            rows.add(new BalanceRow(p.id(), p.article(), p.name(), p.categoryName(), p.unitCode(),
                    qty, p.retailPrice(), value));
        }
        return new BalanceReport(date, rows, total);
    }
}
