package com.stratlab.engine.portfolio;

import com.stratlab.engine.commission.CommissionModel;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Парите и позицията по време на един backtest. Състоянието се променя само през
 * {@link #execute}, затова парите никога не стават отрицателни и не може да се продаде нещо,
 * което не притежаваме.
 */
public final class Portfolio implements PortfolioView {

    /** Точността, с която се записват количествата. Под нея сделката на практика е за нула броя. */
    private static final double MIN_QUANTITY = 1e-10;

    private final CommissionModel commissionModel;
    private final Position position = new Position();
    private double cash;

    public Portfolio(double initialCash, CommissionModel commissionModel) {
        if (!(initialCash > 0 && initialCash < Double.POSITIVE_INFINITY)) {
            throw new IllegalArgumentException("Началният капитал трябва да е положителен: " + initialCash);
        }
        this.cash = initialCash;
        this.commissionModel = Objects.requireNonNull(commissionModel, "commissionModel");
    }

    /**
     * Изпълнява нареждането на дадената цена.
     *
     * @throws OrderRejectedException ако парите или позицията не стигат; тогава нищо не се променя
     */
    public Trade execute(Order order, double price, LocalDate date) {
        Objects.requireNonNull(date, "date");
        requireValidPrice(price);
        return switch (order.side()) {
            case BUY -> buy(order.cashAmount(), price, date);
            case SELL -> sellAll(price, date);
        };
    }

    private Trade buy(double amount, double price, LocalDate date) {
        if (amount > cash) {
            throw new OrderRejectedException("Недостатъчно пари: нужни са " + amount + ", налични са " + cash);
        }
        double quantity = commissionModel.affordableQuantity(price, amount);
        if (!(quantity >= MIN_QUANTITY)) {
            throw new OrderRejectedException("След комисионната сумата " + amount + " не стига за покупка");
        }
        double commission = commissionModel.calculate(price, quantity);
        // При покупка с всички пари закръглянето на double може да даде нищожен минус, напр. -1e-12.
        cash = Math.max(0, cash - price * quantity - commission);
        position.increase(quantity, price);
        return new Trade(date, Side.BUY, price, quantity, commission);
    }

    private Trade sellAll(double price, LocalDate date) {
        if (!position.isOpen()) {
            throw new OrderRejectedException("Няма отворена позиция за продажба");
        }
        double quantity = position.quantity();
        double commission = commissionModel.calculate(price, quantity);
        double cashAfter = cash + price * quantity - commission;
        if (cashAfter < 0) {
            throw new OrderRejectedException("Парите не стигат за комисионната " + commission);
        }
        cash = cashAfter;
        position.close();
        return new Trade(date, Side.SELL, price, quantity, commission);
    }

    @Override
    public double equity(double price) {
        requireValidPrice(price);
        return cash + position.quantity() * price;
    }

    @Override
    public double cash() {
        return cash;
    }

    @Override
    public Position position() {
        return position;
    }

    private static void requireValidPrice(double price) {
        if (!(price > 0 && price < Double.POSITIVE_INFINITY)) {
            throw new IllegalArgumentException("Цената трябва да е положителна: " + price);
        }
    }
}
