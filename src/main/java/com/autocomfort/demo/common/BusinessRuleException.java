package com.autocomfort.demo.common;

/**
 * Нарушено бизнес-правило (П1–П10): операция отклонена, а сообщение можно
 * показать пользователю как есть. Наследует RuntimeException, поэтому
 * {@code @Transactional} откатывает транзакцию, если исключение вылетело из метода.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
