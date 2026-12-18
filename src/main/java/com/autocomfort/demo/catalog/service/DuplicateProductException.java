package com.autocomfort.demo.catalog.service;

import com.autocomfort.demo.common.BusinessRuleException;

/** П8: артикул или штрихкод уже есть у другого товара. */
public class DuplicateProductException extends BusinessRuleException {

    public DuplicateProductException(String message) {
        super(message);
    }
}
