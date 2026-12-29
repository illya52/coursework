package ua.sumdu.coursework.service;

/** Помилка у даних, введених користувачем або прочитаних із файла. */
public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }
}
