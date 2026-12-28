package com.stratlab.app.worker;

/** Задачата не може да се изпълни по причина, която потребителят трябва да види. */
class JobFailedException extends RuntimeException {

    JobFailedException(String message) {
        super(message);
    }
}
