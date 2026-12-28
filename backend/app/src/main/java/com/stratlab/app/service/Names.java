package com.stratlab.app.service;

/** Проверка на имената, които потребителят измисля. */
final class Names {

    private Names() {
    }

    /** Връща името без интервали в началото и края. */
    static String validate(String name, int maxLength) {
        if (name == null || name.isBlank()) {
            throw new InvalidRequestException("Името не може да е празно");
        }
        String trimmed = name.strip();
        if (trimmed.length() > maxLength) {
            throw new InvalidRequestException("Името може да е най-много " + maxLength + " знака");
        }
        return trimmed;
    }
}
