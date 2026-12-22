package com.stockwise.inventory.common;

/**
 * A request that breaks a business rule, such as selling more than is in stock.
 *
 * <p>The message is shown to the user as it is, so write it in plain language. Being
 * unchecked, it also rolls back the surrounding database transaction.
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
