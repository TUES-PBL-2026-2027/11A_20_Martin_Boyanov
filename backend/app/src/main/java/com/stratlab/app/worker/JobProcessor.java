package com.stratlab.app.worker;

import java.util.Optional;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Изпълнява задачите от една опашка: взима, чете, смята и записва. Редът е еднакъв за
 * backtest и за Monte Carlo, различават се само опашката и изчислението.
 */
class JobProcessor<I, O> {

    private static final Logger log = LoggerFactory.getLogger(JobProcessor.class);

    private final String name;
    private final JobQueue<I, O> queue;
    private final Function<I, O> computation;

    JobProcessor(String name, JobQueue<I, O> queue, Function<I, O> computation) {
        this.name = name;
        this.queue = queue;
        this.computation = computation;
    }

    /**
     * Изпълнява една задача. Грешката в нея я прави FAILED, но не спира worker-а.
     *
     * @return {@code false}, ако няма чакащи задачи
     */
    boolean processNext() {
        Optional<Long> claimed = queue.claim();
        if (claimed.isEmpty()) {
            return false;
        }
        Long id = claimed.get();
        try {
            I input = queue.load(id);
            O result = computation.apply(input);   // тук няма отворена транзакция
            queue.complete(id, result);
            log.info("{} {}: готово", name, id);
        } catch (JobFailedException e) {
            log.info("{} {}: {}", name, id, e.getMessage());
            queue.fail(id, e.getMessage());
        } catch (RuntimeException e) {
            // Подробностите са за лога, а не за потребителя.
            log.error("{} {}: неочаквана грешка", name, id, e);
            queue.fail(id, "Неочаквана грешка при изпълнението");
        }
        return true;
    }
}
