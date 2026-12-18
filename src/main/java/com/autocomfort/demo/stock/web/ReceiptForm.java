package com.autocomfort.demo.stock.web;

import java.util.ArrayList;
import java.util.List;

import com.autocomfort.demo.common.web.LineForm;
import com.autocomfort.demo.stock.service.ReceiptCommand;

/** Форма приёмки (S05). price в строке — закупочная цена. */
public class ReceiptForm {

    private Long supplierId;
    private List<LineForm> lines = new ArrayList<>();

    public ReceiptCommand toCommand() {
        return new ReceiptCommand(supplierId, lines.stream()
                .filter(l -> l != null && !l.isBlank())
                .map(l -> new ReceiptCommand.Line(l.getProductId(), l.getQuantity(), l.getPrice()))
                .toList());
    }

    public Long getSupplierId() { return supplierId; }
    public void setSupplierId(Long supplierId) { this.supplierId = supplierId; }
    public List<LineForm> getLines() { return lines; }
    public void setLines(List<LineForm> lines) { this.lines = lines; }
}
