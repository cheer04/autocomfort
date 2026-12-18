package com.autocomfort.demo.sales.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.autocomfort.demo.catalog.domain.ProductInfo;
import com.autocomfort.demo.catalog.service.ProductService;
import com.autocomfort.demo.common.BusinessRuleException;
import com.autocomfort.demo.common.NotFoundException;
import com.autocomfort.demo.common.view.DocumentView;
import com.autocomfort.demo.sales.domain.CustomerReturn;
import com.autocomfort.demo.sales.domain.Sale;
import com.autocomfort.demo.sales.domain.SaleItem;
import com.autocomfort.demo.sales.domain.Shift;
import com.autocomfort.demo.sales.repository.ReturnRepository;
import com.autocomfort.demo.sales.repository.SaleRepository;
import com.autocomfort.demo.sales.repository.SaleRepository.SaleSummaryRow;
import com.autocomfort.demo.sales.repository.ShiftRepository;
import com.autocomfort.demo.stock.domain.DocumentRef;
import com.autocomfort.demo.stock.service.InsufficientStockException;
import com.autocomfort.demo.stock.service.StockService;
import com.autocomfort.demo.users.service.UserService;

/** Продажа (UC-03): чек + расход по каждой строке, в одной транзакции. */
@Service
public class SaleService {

    private final SaleRepository saleRepository;
    private final ReturnRepository returnRepository;
    private final ShiftRepository shiftRepository;
    private final ShiftService shiftService;
    private final StockService stockService;
    private final ProductService productService;
    private final UserService userService;

    public SaleService(SaleRepository saleRepository,
                       ReturnRepository returnRepository,
                       ShiftRepository shiftRepository,
                       ShiftService shiftService,
                       StockService stockService,
                       ProductService productService,
                       UserService userService) {
        this.saleRepository = saleRepository;
        this.returnRepository = returnRepository;
        this.shiftRepository = shiftRepository;
        this.shiftService = shiftService;
        this.stockService = stockService;
        this.productService = productService;
        this.userService = userService;
    }

    @PreAuthorize("hasRole('SELLER')")
    @Transactional
    public Long post(SaleCommand command, Long sellerId) {
        Shift shift = shiftService.requireOpenLocked(sellerId); // П5

        // Один товар, пробитый дважды, — одна строка чека с суммой количеств.
        // TreeMap сразу сортирует по id товара (порядок блокировок, см. ReceiptService).
        Map<Long, BigDecimal> quantities = new TreeMap<>();
        List<SaleCommand.Line> lines = command.lines() == null ? List.of() : command.lines();
        for (int i = 0; i < lines.size(); i++) {
            SaleCommand.Line line = lines.get(i);
            if (line.productId() == null) {
                throw new BusinessRuleException("Строка " + (i + 1) + ": выберите товар");
            }
            if (line.quantity() == null || line.quantity().signum() <= 0) {
                throw new BusinessRuleException("Строка " + (i + 1) + ": количество должно быть больше нуля"); // П10
            }
            quantities.merge(line.productId(), line.quantity(), BigDecimal::add);
        }
        if (quantities.isEmpty()) {
            throw new BusinessRuleException("Чек пуст: добавьте товар");
        }

        Map<Long, BigDecimal> prices = productService.currentPrices(quantities.keySet()); // П9
        Long saleId = saleRepository.insertHeader(shift.id());
        for (Map.Entry<Long, BigDecimal> e : quantities.entrySet()) {
            Long productId = e.getKey();
            BigDecimal price = prices.get(productId);
            if (price == null) {
                throw new BusinessRuleException("Товар не найден: " + productId);
            }
            saleRepository.insertItem(new SaleItem(null, saleId, productId, e.getValue(), price));
            try {
                stockService.decrease(productId, e.getValue(), DocumentRef.sale(saleId), sellerId);
            } catch (InsufficientStockException ex) {
                throw ex.withProductName(productService.info(productId).name());
            }
        }
        return saleId;
    }

    public Sale get(Long id) {
        return saleRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Чек не найден: " + id));
    }

    public Optional<Sale> findByNumber(String number) {
        if (number == null || number.isBlank()) {
            return Optional.empty();
        }
        String n = number.trim().toUpperCase();
        // Разрешаем вводить номер без префикса: «15» → «Ч-15».
        if (n.chars().allMatch(Character::isDigit)) {
            n = "Ч-" + n;
        }
        return saleRepository.findByNumber(n);
    }

    public List<SaleItem> items(Long saleId) {
        return saleRepository.findItems(saleId);
    }

    @PreAuthorize("hasAnyRole('SELLER', 'MANAGER')")
    public List<SaleSummaryRow> salesOn(LocalDate date) {
        return saleRepository.summariesOn(date);
    }

    public List<SaleSummaryRow> salesOfShift(Long shiftId) {
        return saleRepository.summariesOfShift(shiftId);
    }

    public DocumentView view(Long id) {
        Sale sale = get(id);
        List<SaleItem> items = saleRepository.findItems(id);
        Map<Long, ProductInfo> products = productService.describe(items.stream().map(SaleItem::productId).toList());
        BigDecimal total = BigDecimal.ZERO;
        List<DocumentView.Line> lines = new ArrayList<>();
        for (SaleItem item : items) {
            ProductInfo p = products.get(item.productId());
            BigDecimal sum = item.quantity().multiply(item.price()).setScale(2, RoundingMode.HALF_UP);
            total = total.add(sum);
            lines.add(new DocumentView.Line(p.id(), p.article(), p.name(), p.unitCode(),
                    item.quantity(), item.price(), sum));
        }
        Shift shift = shiftRepository.findById(sale.shiftId()).orElseThrow();
        List<DocumentView.Detail> details = new ArrayList<>();
        details.add(DocumentView.Detail.of("Смена", "№ " + shift.id()));
        for (CustomerReturn r : returnRepository.findBySale(id)) {
            details.add(new DocumentView.Detail("Возврат", r.number(), "/sales/returns/" + r.id()));
        }
        return new DocumentView("Чек", sale.number(), sale.postedAt(),
                userService.fullName(shift.sellerId()), details, lines, true, total);
    }
}
