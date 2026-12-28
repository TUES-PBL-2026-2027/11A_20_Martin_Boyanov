package com.stratlab.app.worker;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Проверява периодично опашките и изпълнява всичко чакащо. Включва се само с profile
 * {@code worker}: същият код без него е api. Може да работят няколко worker-а едновременно.
 */
@Component
@Profile("worker")
@EnableScheduling
class Worker {

    private final List<JobProcessor<?, ?>> processors;

    Worker(List<JobProcessor<?, ?>> processors) {
        this.processors = processors;
    }

    @Scheduled(fixedDelayString = "${stratlab.worker.poll-interval}")
    void run() {
        boolean foundWork;
        do {
            foundWork = false;
            // По една задача от всяка опашка, за да не чака едната, докато другата е пълна.
            for (JobProcessor<?, ?> processor : processors) {
                foundWork |= processor.processNext();
            }
        } while (foundWork);
    }
}
