package com.autocomfort.demo.users.domain;

/** Роль сотрудника (ADR-002). Имена совпадают с CHECK app_user_role_check. */
public enum Role {
    STOREKEEPER("Товаровед"),
    SELLER("Продавец-кассир"),
    MANAGER("Руководитель");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
