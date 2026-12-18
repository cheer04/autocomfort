package com.autocomfort.demo.stock.service;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.autocomfort.demo.stock.domain.DocumentRef;
import com.autocomfort.demo.stock.domain.StockMovement;
import com.autocomfort.demo.stock.repository.StockRepository;

/**
 * Единственное место, которое меняет остатки (ADR-009). Каждый вызов делает
 * две записи: меняет stock_balance и добавляет строку в stock_movement — так
 * сохраняется П2 «остаток = сумма движений».
 * <p>
 * Своей транзакции здесь нет: методы вызываются из проведения документа,
 * у которого уже есть {@code @Transactional}, и всё делается в ней (П3).
 */
@Service
public class StockService {

    private final StockRepository stockRepository;

    public StockService(StockRepository stockRepository) {
        this.stockRepository = stockRepository;
    }

    /** Приход: приёмка или возврат покупателя. */
    public void increase(Long productId, BigDecimal quantity, DocumentRef document, Long userId) {
        requirePositive(quantity);
        stockRepository.addToBalance(productId, quantity);
        stockRepository.insertMovement(new StockMovement(
                null, productId, quantity, document.type(), null, userId, document));
    }

    /** Расход: списание или продажа. Не хватает — InsufficientStockException, ничего не меняется. */
    public void decrease(Long productId, BigDecimal quantity, DocumentRef document, Long userId) {
        requirePositive(quantity);
        boolean decreased = stockRepository.decreaseIfEnough(productId, quantity);
        if (!decreased) {
            throw new InsufficientStockException(productId, quantity, balanceOf(productId));
        }
        stockRepository.insertMovement(new StockMovement(
                null, productId, quantity.negate(), document.type(), null, userId, document));
    }

    public BigDecimal balanceOf(Long productId) {
        return stockRepository.findBalance(productId).orElse(BigDecimal.ZERO);
    }

    /** Остатки по набору товаров; для товара, который ни разу не приходил, — 0. */
    public Map<Long, BigDecimal> balancesOf(Collection<Long> productIds) {
        Map<Long, BigDecimal> found = stockRepository.findBalances(productIds);
        Map<Long, BigDecimal> result = new HashMap<>();
        for (Long id : productIds) {
            result.put(id, found.getOrDefault(id, BigDecimal.ZERO));
        }
        return result;
    }

    /** П10. Проверка и в сервисе документа, и здесь: StockService не доверяет вызывающему. */
    private static void requirePositive(BigDecimal quantity) {
        if (quantity == null || quantity.signum() <= 0) {
            throw new IllegalArgumentException("Количество должно быть больше нуля: " + quantity);
        }
    }
}
