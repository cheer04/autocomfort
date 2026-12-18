package com.autocomfort.demo.stock;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.autocomfort.demo.stock.domain.MovementRow;
import com.autocomfort.demo.stock.domain.StockMovement;
import com.autocomfort.demo.stock.repository.StockRepository;

/**
 * Подделка хранилища остатков (ADR-010): те же правила, что у настоящего,
 * но всё в памяти. Позволяет проверить StockService за миллисекунды, без базы.
 */
public class FakeStockRepository implements StockRepository {

    public final Map<Long, BigDecimal> balances = new HashMap<>();
    public final List<StockMovement> movements = new ArrayList<>();

    @Override
    public void insertMovement(StockMovement movement) {
        movements.add(movement);
    }

    @Override
    public void addToBalance(Long productId, BigDecimal quantity) {
        balances.merge(productId, quantity, BigDecimal::add);
    }

    @Override
    public boolean decreaseIfEnough(Long productId, BigDecimal quantity) {
        BigDecimal current = balances.get(productId);
        if (current == null || current.compareTo(quantity) < 0) {
            return false;
        }
        balances.put(productId, current.subtract(quantity));
        return true;
    }

    @Override
    public Optional<BigDecimal> findBalance(Long productId) {
        return Optional.ofNullable(balances.get(productId));
    }

    @Override
    public Map<Long, BigDecimal> findBalances(Collection<Long> productIds) {
        Map<Long, BigDecimal> result = new HashMap<>();
        for (Long id : productIds) {
            if (balances.containsKey(id)) {
                result.put(id, balances.get(id));
            }
        }
        return result;
    }

    @Override
    public BigDecimal sumMovements(Long productId) {
        return movements.stream()
                .filter(m -> m.productId().equals(productId))
                .map(StockMovement::quantityChange)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public List<MovementRow> movementsOf(Long productId) {
        throw new UnsupportedOperationException("не нужно в unit-тестах");
    }

    @Override
    public Map<Long, BigDecimal> balancesOn(LocalDate date) {
        throw new UnsupportedOperationException("не нужно в unit-тестах");
    }
}
