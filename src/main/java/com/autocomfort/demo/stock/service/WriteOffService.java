package com.autocomfort.demo.stock.service;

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
import com.autocomfort.demo.stock.domain.WriteOff;
import com.autocomfort.demo.stock.domain.WriteOffItem;
import com.autocomfort.demo.stock.repository.WriteOffRepository;
import com.autocomfort.demo.users.service.UserService;

/** Списание товара (UC-08). Не хватает остатка хоть по одной строке — не проводится ничего (П1, П3). */
@Service
public class WriteOffService {

    private final WriteOffRepository writeOffRepository;
    private final StockService stockService;
    private final ProductService productService;
    private final UserService userService;

    public WriteOffService(WriteOffRepository writeOffRepository,
                           StockService stockService,
                           ProductService productService,
                           UserService userService) {
        this.writeOffRepository = writeOffRepository;
        this.stockService = stockService;
        this.productService = productService;
        this.userService = userService;
    }

    @PreAuthorize("hasRole('STOREKEEPER')")
    @Transactional
    public Long post(WriteOffCommand command, Long userId) {
        if (command.reason() == null) {
            throw new BusinessRuleException("Укажите причину списания");
        }
        List<WriteOffCommand.Line> lines = command.lines() == null ? List.of() : command.lines();
        Lines.validate(lines.stream().map(l -> new Lines.Check(l.productId(), l.quantity())).toList());

        Long writeOffId = writeOffRepository.insertHeader(command.reason(), userId);
        List<WriteOffCommand.Line> sorted = new ArrayList<>(lines);
        sorted.sort(Comparator.comparing(WriteOffCommand.Line::productId));
        for (WriteOffCommand.Line line : sorted) {
            writeOffRepository.insertItem(new WriteOffItem(null, writeOffId, line.productId(), line.quantity()));
            try {
                stockService.decrease(line.productId(), line.quantity(), DocumentRef.writeOff(writeOffId), userId);
            } catch (InsufficientStockException e) {
                throw e.withProductName(productService.info(line.productId()).name());
            }
        }
        return writeOffId;
    }

    public WriteOff get(Long id) {
        return writeOffRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Списание не найдено: " + id));
    }

    public DocumentView view(Long id) {
        WriteOff writeOff = get(id);
        List<WriteOffItem> items = writeOffRepository.findItems(id);
        Map<Long, ProductInfo> products = productService.describe(items.stream().map(WriteOffItem::productId).toList());
        List<DocumentView.Line> lines = new ArrayList<>();
        for (WriteOffItem item : items) {
            ProductInfo p = products.get(item.productId());
            lines.add(new DocumentView.Line(p.id(), p.article(), p.name(), p.unitCode(), item.quantity(), null, null));
        }
        return new DocumentView("Списание", writeOff.number(), writeOff.postedAt(),
                userService.fullName(writeOff.postedBy()),
                List.of(DocumentView.Detail.of("Причина", writeOff.reason().label())),
                lines, false, null);
    }
}
