package com.autocomfort.demo.sales.web;

import java.util.ArrayList;
import java.util.List;

import com.autocomfort.demo.common.web.LineForm;
import com.autocomfort.demo.sales.service.SaleCommand;

/** Форма кассы (S07). Цена в строке только для показа: сервис берёт её из каталога (П9). */
public class SaleForm {

    private List<LineForm> lines = new ArrayList<>();

    public SaleCommand toCommand() {
        return new SaleCommand(lines.stream()
                .filter(l -> l != null && !l.isBlank())
                .map(l -> new SaleCommand.Line(l.getProductId(), l.getQuantity()))
                .toList());
    }

    public List<LineForm> getLines() { return lines; }
    public void setLines(List<LineForm> lines) { this.lines = lines; }
}
