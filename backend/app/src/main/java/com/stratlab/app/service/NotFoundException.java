package com.stratlab.app.service;

/** Търсеното не съществува или е на друг потребител. Двата случая нарочно не се различават. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
