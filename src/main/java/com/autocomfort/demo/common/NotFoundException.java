package com.autocomfort.demo.common;

/** Запрошенный объект (товар, документ) не существует. Показывается как страница 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
