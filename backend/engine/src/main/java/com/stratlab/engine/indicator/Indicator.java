package com.stratlab.engine.indicator;

/**
 * Технически индикатор, който се изчислява цена по цена. Вижда само вече подадените цени,
 * затова не може да ползва бъдещето.
 */
public interface Indicator {

    /** Добавя следващата цена (цената на затваряне за деня). */
    void update(double price);

    /** Дали вече има достатъчно цени за стойност. */
    boolean isReady();

    /** @throws IllegalStateException ако индикаторът още не е готов */
    double value();
}
