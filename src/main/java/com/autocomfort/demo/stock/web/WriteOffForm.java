package com.autocomfort.demo.stock.web;

import java.util.ArrayList;
import java.util.List;

import com.autocomfort.demo.common.web.LineForm;
import com.autocomfort.demo.stock.domain.WriteOffReason;
import com.autocomfort.demo.stock.service.WriteOffCommand;

/** Форма списания (S06). */
public class WriteOffForm {

    private WriteOffReason reason;
    private List<LineForm> lines = new ArrayList<>();

    public WriteOffCommand toCommand() {
        return new WriteOffCommand(reason, lines.stream()
                .filter(l -> l != null && !l.isBlank())
                .map(l -> new WriteOffCommand.Line(l.getProductId(), l.getQuantity()))
                .toList());
    }

    public WriteOffReason getReason() { return reason; }
    public void setReason(WriteOffReason reason) { this.reason = reason; }
    public List<LineForm> getLines() { return lines; }
    public void setLines(List<LineForm> lines) { this.lines = lines; }
}
