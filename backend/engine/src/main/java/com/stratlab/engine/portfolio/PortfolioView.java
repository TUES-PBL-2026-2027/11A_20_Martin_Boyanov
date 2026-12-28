package com.stratlab.engine.portfolio;

/**
 * Портфейлът само за четене. Това виждат стратегиите: могат да проверят парите и позицията,
 * но сделка става единствено през двигателя, който изпълнява нарежданията на следващия ден.
 */
public interface PortfolioView {

    double cash();

    Position position();

    /** Общата стойност (пари + позиция) при дадена цена на актива. */
    double equity(double price);
}
