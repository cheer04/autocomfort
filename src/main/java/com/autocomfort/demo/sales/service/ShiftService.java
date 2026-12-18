package com.autocomfort.demo.sales.service;

import java.util.List;
import java.util.Optional;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.autocomfort.demo.common.BusinessRuleException;
import com.autocomfort.demo.common.NotFoundException;
import com.autocomfort.demo.sales.domain.Shift;
import com.autocomfort.demo.sales.repository.ShiftRepository;

/** Кассовые смены (UC-06). */
@Service
public class ShiftService {

    private final ShiftRepository shiftRepository;

    public ShiftService(ShiftRepository shiftRepository) {
        this.shiftRepository = shiftRepository;
    }

    public Optional<Shift> currentOpen(Long sellerId) {
        return shiftRepository.findOpenBySeller(sellerId);
    }

    @PreAuthorize("hasRole('SELLER')")
    @Transactional
    public Long open(Long sellerId) {
        try {
            return shiftRepository.open(sellerId);
        } catch (DuplicateKeyException e) {
            // Сработал частичный уникальный индекс: открытая смена уже есть (П6).
            throw new BusinessRuleException("Смена уже открыта");
        }
    }

    @PreAuthorize("hasRole('SELLER')")
    @Transactional
    public ShiftSummary close(Long sellerId) {
        Shift shift = shiftRepository.lockOpenBySeller(sellerId)
                .orElseThrow(() -> new BusinessRuleException("Нет открытой смены"));
        shiftRepository.close(shift.id());
        return summary(shift.id());
    }

    /**
     * П5: открытая смена продавца, заблокированная до конца транзакции.
     * Вызывается из проведения чека и возврата — внутри их транзакции.
     */
    public Shift requireOpenLocked(Long sellerId) {
        return shiftRepository.lockOpenBySeller(sellerId)
                .orElseThrow(() -> new BusinessRuleException("Откройте смену, чтобы проводить продажи и возвраты"));
    }

    public ShiftSummary summary(Long shiftId) {
        Shift shift = shiftRepository.findById(shiftId)
                .orElseThrow(() -> new NotFoundException("Смена не найдена: " + shiftId));
        return new ShiftSummary(shift,
                shiftRepository.salesCount(shiftId), shiftRepository.salesTotal(shiftId),
                shiftRepository.returnsCount(shiftId), shiftRepository.returnsTotal(shiftId));
    }

    public List<Shift> recent(Long sellerId) {
        return shiftRepository.recentBySeller(sellerId, 10);
    }
}
