package com.autocomfort.demo.stock.domain;

/** Причина списания (UC-08). Имена совпадают с CHECK write_off_reason_check. */
public enum WriteOffReason {
    DEFECT("Брак"),
    SPOILAGE("Порча"),
    LOSS("Утеря"),
    OWN_NEEDS("Собственные нужды"),
    ACCOUNTING_ERROR("Ошибка учёта");

    private final String label;

    WriteOffReason(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
