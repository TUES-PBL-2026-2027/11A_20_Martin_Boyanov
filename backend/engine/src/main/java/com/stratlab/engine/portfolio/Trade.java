package com.stratlab.engine.portfolio;

import java.time.LocalDate;

/** Изпълнена сделка. Цената е без комисионната, която е записана отделно. */
public record Trade(LocalDate date, Side side, double price, double quantity, double commission) {
}
