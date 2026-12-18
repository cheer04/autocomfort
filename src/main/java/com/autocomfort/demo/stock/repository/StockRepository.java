package com.autocomfort.demo.stock.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.autocomfort.demo.stock.domain.MovementRow;
import com.autocomfort.demo.stock.domain.StockMovement;

/**
 * Хранилище остатков: журнал движений + таблица текущих остатков (ADR-009).
 * Интерфейс нужен, чтобы StockService можно было проверить на подделке без базы (ADR-010).
 */
public interface StockRepository {

    void insertMovement(StockMovement movement);

    /** Прибавить к остатку; если строки ещё нет — создать её. */
    void addToBalance(Long productId, BigDecimal quantity);

    /**
     * Уменьшить остаток, только если хватает (П1). Проверка и вычитание — один
     * UPDATE, поэтому две одновременные продажи не уведут остаток в минус.
     *
     * @return true — уменьшили; false — не хватило (или товара нет на складе)
     */
    boolean decreaseIfEnough(Long productId, BigDecimal quantity);

    Optional<BigDecimal> findBalance(Long productId);

    /** Остатки по набору товаров; товаров без строки в stock_balance в ответе нет. */
    Map<Long, BigDecimal> findBalances(Collection<Long> productIds);

    /** Сумма всех движений товара (для проверки П2). */
    BigDecimal sumMovements(Long productId);

    /** Журнал движений товара с номерами документов, от новых к старым. */
    List<MovementRow> movementsOf(Long productId);

    /** Остатки на конец дня date = сумма движений до конца этого дня (UC-10). */
    Map<Long, BigDecimal> balancesOn(LocalDate date);
}
