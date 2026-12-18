package com.autocomfort.demo.sales.web;

import java.util.ArrayList;
import java.util.List;

import com.autocomfort.demo.common.web.LineForm;
import com.autocomfort.demo.sales.service.ReturnCommand;

/** Форма возврата (S11): по строке на каждый товар чека, количество к возврату. */
public class ReturnForm {

    private Long saleId;
    private String reason;
    private List<LineForm> lines = new ArrayList<>();

    public ReturnCommand toCommand() {
        return new ReturnCommand(saleId, reason, lines.stream()
                .filter(l -> l != null && l.getProductId() != null)
                .map(l -> new ReturnCommand.Line(l.getProductId(), l.getQuantity()))
                .toList());
    }

    public Long getSaleId() { return saleId; }
    public void setSaleId(Long saleId) { this.saleId = saleId; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public List<LineForm> getLines() { return lines; }
    public void setLines(List<LineForm> lines) { this.lines = lines; }
}
