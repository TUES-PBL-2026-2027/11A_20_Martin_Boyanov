package com.stratlab.engine.portfolio;

/** Нареждането не може да се изпълни (няма пари или няма какво да се продаде). Портфейлът не е променен. */
public class OrderRejectedException extends RuntimeException {

    public OrderRejectedException(String message) {
        super(message);
    }
}
