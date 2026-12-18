package com.autocomfort.demo.sales.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
import com.autocomfort.demo.sales.domain.CustomerReturnItem;
import com.autocomfort.demo.sales.domain.Sale;
import com.autocomfort.demo.sales.domain.SaleItem;
import com.autocomfort.demo.sales.domain.Shift;
import com.autocomfort.demo.sales.repository.ReturnRepository;
import com.autocomfort.demo.sales.repository.SaleRepository;
import com.autocomfort.demo.stock.domain.DocumentRef;
import com.autocomfort.demo.stock.service.Quantities;
import com.autocomfort.demo.stock.service.StockService;
import com.autocomfort.demo.users.service.UserService;

/** Возврат покупателя (UC-04): документ по чеку + приход на склад. */
@Service
public class ReturnService {

    private final ReturnRepository returnRepository;
    private final SaleRepository saleRepository;
    private final ShiftService shiftService;
    private final StockService stockService;
    private final ProductService productService;
    private final UserService userService;

    public ReturnService(ReturnRepository returnRepository,
                         SaleRepository saleRepository,
                         ShiftService shiftService,
                         StockService stockService,
                         ProductService productService,
                         UserService userService) {
        this.returnRepository = returnRepository;
        this.saleRepository = saleRepository;
        this.shiftService = shiftService;
        this.stockService = stockService;
        this.productService = productService;
        this.userService = userService;
    }

    /** Строки чека и сколько по каждой ещё можно вернуть. */
    public List<ReturnableLine> returnable(Long saleId) {
        List<SaleItem> items = saleRepository.findItems(saleId);
        Map<Long, BigDecimal> returned = returnRepository.returnedQuantities(saleId);
        Map<Long, ProductInfo> products = productService.describe(items.stream().map(SaleItem::productId).toList());
        List<ReturnableLine> result = new ArrayList<>();
        for (SaleItem item : items) {
            ProductInfo p = products.get(item.productId());
            BigDecimal already = returned.getOrDefault(item.productId(), BigDecimal.ZERO);
            result.add(new ReturnableLine(p.id(), p.article(), p.name(), p.unitCode(), item.price(),
                    item.quantity(), already, item.quantity().subtract(already)));
        }
        return result;
    }

    @PreAuthorize("hasRole('SELLER')")
    @Transactional
    public Long post(ReturnCommand command, Long sellerId) {
        Shift shift = shiftService.requireOpenLocked(sellerId); // П5
        if (command.saleId() == null) {
            throw new BusinessRuleException("Не указан чек");
        }
        // Блокируем чек: параллельный возврат по нему подождёт и увидит наш (П7).
        Sale sale = saleRepository.lockById(command.saleId())
                .orElseThrow(() -> new NotFoundException("Чек не найден: " + command.saleId()));
        if (command.reason() == null || command.reason().isBlank()) {
            throw new BusinessRuleException("Укажите причину возврата");
        }

        Map<Long, BigDecimal> quantities = new TreeMap<>();
        List<ReturnCommand.Line> lines = command.lines() == null ? List.of() : command.lines();
        for (ReturnCommand.Line line : lines) {
            if (line.productId() == null || line.quantity() == null || line.quantity().signum() == 0) {
                continue; // эту строку чека не возвращают
            }
            if (line.quantity().signum() < 0) {
                throw new BusinessRuleException("Количество не может быть отрицательным"); // П10
            }
            quantities.merge(line.productId(), line.quantity(), BigDecimal::add);
        }
        if (quantities.isEmpty()) {
            throw new BusinessRuleException("Укажите, сколько товара возвращают");
        }

        Map<Long, ReturnableLine> available = new TreeMap<>();
        for (ReturnableLine r : returnable(sale.id())) {
            available.put(r.productId(), r);
        }
        for (Map.Entry<Long, BigDecimal> e : quantities.entrySet()) {
            ReturnableLine r = available.get(e.getKey());
            if (r == null) {
                throw new BusinessRuleException("Этого товара нет в чеке " + sale.number());
            }
            if (e.getValue().compareTo(r.available()) > 0) { // П7
                throw new BusinessRuleException("«" + r.name() + "»: можно вернуть не больше "
                        + Quantities.format(r.available()) + " (продано " + Quantities.format(r.sold())
                        + ", уже возвращено " + Quantities.format(r.returned()) + ")");
            }
        }

        Long returnId = returnRepository.insertHeader(shift.id(), sale.id(), command.reason().trim());
        for (Map.Entry<Long, BigDecimal> e : quantities.entrySet()) {
            returnRepository.insertItem(new CustomerReturnItem(null, returnId, e.getKey(), e.getValue()));
            stockService.increase(e.getKey(), e.getValue(), DocumentRef.customerReturn(returnId), sellerId);
        }
        return returnId;
    }

    public CustomerReturn get(Long id) {
        return returnRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Возврат не найден: " + id));
    }

    public DocumentView view(Long id) {
        CustomerReturn ret = get(id);
        Sale sale = saleRepository.findById(ret.saleId()).orElseThrow();
        Map<Long, BigDecimal> prices = new TreeMap<>();
        for (SaleItem item : saleRepository.findItems(sale.id())) {
            prices.put(item.productId(), item.price());
        }
        List<CustomerReturnItem> items = returnRepository.findItems(id);
        Map<Long, ProductInfo> products = productService.describe(items.stream().map(CustomerReturnItem::productId).toList());
        BigDecimal total = BigDecimal.ZERO;
        List<DocumentView.Line> lines = new ArrayList<>();
        for (CustomerReturnItem item : items) {
            ProductInfo p = products.get(item.productId());
            BigDecimal price = prices.get(item.productId());
            BigDecimal sum = item.quantity().multiply(price).setScale(2, RoundingMode.HALF_UP);
            total = total.add(sum);
            lines.add(new DocumentView.Line(p.id(), p.article(), p.name(), p.unitCode(), item.quantity(), price, sum));
        }
        Shift shift = shiftService.summary(ret.shiftId()).shift();
        return new DocumentView("Возврат покупателя", ret.number(), ret.postedAt(),
                userService.fullName(shift.sellerId()),
                List.of(new DocumentView.Detail("Чек", sale.number(), "/sales/sales/" + sale.id()),
                        DocumentView.Detail.of("Причина", ret.reason())),
                lines, true, total);
    }
}
