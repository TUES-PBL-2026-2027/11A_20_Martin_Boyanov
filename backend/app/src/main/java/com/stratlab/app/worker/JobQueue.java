package com.stratlab.app.worker;

import java.util.Optional;

/**
 * Опашка със задачи в базата. Всеки метод е отделна кратка транзакция, за да не се държи връзка
 * с базата, докато се смята.
 *
 * @param <I> данните, нужни за изчислението
 * @param <O> резултатът от него
 */
interface JobQueue<I, O> {

    /** Взима следващата чакаща задача и я прави RUNNING. Празно, ако няма такава. */
    Optional<Long> claim();

    /** @throws JobFailedException ако данните не стигат за изчислението */
    I load(Long id);

    /** Записва целия резултат и статуса DONE в една транзакция: или всичко, или нищо. */
    void complete(Long id, O result);

    void fail(Long id, String message);
}
