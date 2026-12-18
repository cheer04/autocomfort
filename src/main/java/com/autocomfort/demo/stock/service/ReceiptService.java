package com.autocomfort.demo.stock.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.autocomfort.demo.catalog.domain.ProductInfo;
import com.autocomfort.demo.catalog.service.ProductService;
import com.autocomfort.demo.common.BusinessRuleException;
import com.autocomfort.demo.common.NotFoundException;
import com.autocomfort.demo.common.view.DocumentView;
import com.autocomfort.demo.stock.domain.DocumentRef;
import com.autocomfort.demo.stock.domain.Receipt;
import com.autocomfort.demo.stock.domain.ReceiptItem;
import com.autocomfort.demo.stock.repository.ReceiptRepository;
import com.autocomfort.demo.stock.repository.SupplierRepository;
import com.autocomfort.demo.users.service.UserService;

/** Приёмка товара (UC-07): документ + приход по каждой строке, всё в одной транзакции. */
@Service
public class ReceiptService {

    private final ReceiptRepository receiptRepository;
    private final SupplierRepository supplierRepository;
    private final StockService stockService;
    private final ProductService productService;
    private final UserService userService;

    public ReceiptService(ReceiptRepository receiptRepository,
                          SupplierRepository supplierRepository,
                          StockService stockService,
                          ProductService productService,
                          UserService userService) {
        this.receiptRepository = receiptRepository;
        this.supplierRepository = supplierRepository;
        this.stockService = stockService;
        this.productService = productService;
        this.userService = userService;
    }

    /**
     * Провести приёмку. Любая ошибка — исключение, и {@code @Transactional}
     * откатывает всё: шапку, строки, остатки и движения (П3).
     *
     * @return id созданной приёмки
     */
    @PreAuthorize("hasRole('STOREKEEPER')")
    @Transactional
    public Long post(ReceiptCommand command, Long userId) {
        if (command.supplierId() == null || supplierRepository.findById(command.supplierId()).isEmpty()) {
            throw new BusinessRuleException("Выберите поставщика");
        }
        List<ReceiptCommand.Line> lines = command.lines() == null ? List.of() : command.lines();
        Lines.validate(lines.stream().map(l -> new Lines.Check(l.productId(), l.quantity())).toList());
        for (int i = 0; i < lines.size(); i++) {
            BigDecimal price = lines.get(i).purchasePrice();
            if (price == null || price.signum() < 0) {
                throw new BusinessRuleException("Строка " + (i + 1) + ": укажите закупочную цену (0 или больше)");
            }
        }

        Long receiptId = receiptRepository.insertHeader(command.supplierId(), userId);
        // Строки — в порядке id товара: если два документа проводятся одновременно,
        // они блокируют строки остатков в одном порядке и не ждут друг друга по кругу.
        List<ReceiptCommand.Line> sorted = new ArrayList<>(lines);
        sorted.sort(Comparator.comparing(ReceiptCommand.Line::productId));
        for (ReceiptCommand.Line line : sorted) {
            receiptRepository.insertItem(new ReceiptItem(
                    null, receiptId, line.productId(), line.quantity(), line.purchasePrice()));
            stockService.increase(line.productId(), line.quantity(), DocumentRef.receipt(receiptId), userId);
        }
        return receiptId;
    }

    public Receipt get(Long id) {
        return receiptRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Приёмка не найдена: " + id));
    }

    /** Данные для страницы документа (S09). */
    public DocumentView view(Long id) {
        Receipt receipt = get(id);
        List<ReceiptItem> items = receiptRepository.findItems(id);
        Map<Long, ProductInfo> products = productService.describe(items.stream().map(ReceiptItem::productId).toList());
        String supplier = supplierRepository.findById(receipt.supplierId()).map(s -> s.name()).orElse("—");

        BigDecimal total = BigDecimal.ZERO;
        List<DocumentView.Line> lines = new ArrayList<>();
        for (ReceiptItem item : items) {
            ProductInfo p = products.get(item.productId());
            BigDecimal sum = item.quantity().multiply(item.purchasePrice()).setScale(2, java.math.RoundingMode.HALF_UP);
            total = total.add(sum);
            lines.add(new DocumentView.Line(p.id(), p.article(), p.name(), p.unitCode(),
                    item.quantity(), item.purchasePrice(), sum));
        }
        return new DocumentView("Приёмка", receipt.number(), receipt.postedAt(),
                userService.fullName(receipt.postedBy()),
                List.of(DocumentView.Detail.of("Поставщик", supplier)),
                lines, true, total);
    }
}
