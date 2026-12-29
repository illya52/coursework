package ua.sumdu.coursework.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.regex.Pattern;

/** Перевірка коректності даних перед записом у базу. */
public final class Validator {

    private static final Pattern NAME = Pattern.compile("\\p{L}[\\p{L}\\d'’ʼ ._\\-]*");
    private static final BigDecimal MAX_SALARY = new BigDecimal("99999.99");

    private Validator() {
    }

    public static String requireText(String value, String field, int maxLength) {
        String text = value == null ? "" : value.trim();
        if (text.isEmpty()) {
            throw new ValidationException("Поле «" + field + "» не може бути порожнім.");
        }
        return limit(text, field, maxLength);
    }

    public static String optionalText(String value, String field, int maxLength) {
        return limit(value == null ? "" : value.trim(), field, maxLength);
    }

    public static String requireName(String value) {
        String text = requireText(value, "Ім'я", 20);
        if (!NAME.matcher(text).matches()) {
            throw new ValidationException("Ім'я має починатися з літери та може містити "
                    + "літери, цифри, пробіл, крапку, апостроф, дефіс і підкреслення.");
        }
        return text;
    }

    /** Перевіряє цілий номер у межах, які дозволяє тип стовпця. */
    public static int requireNumber(Integer value, String field, int max) {
        if (value == null || value < 1 || value > max) {
            throw new ValidationException("Поле «" + field + "» має бути числом від 1 до " + max + ".");
        }
        return value;
    }

    public static Integer parseNumber(String value, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(value.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("Поле «" + field + "» має бути цілим числом.");
        }
    }

    /** Перетворює рядок на суму. Порожній рядок дає null. */
    public static BigDecimal parseAmount(String value, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            BigDecimal amount = new BigDecimal(value.trim().replace(',', '.'));
            if (amount.signum() < 0) {
                throw new ValidationException("Поле «" + field + "» не може бути від'ємним.");
            }
            return amount;
        } catch (NumberFormatException e) {
            throw new ValidationException("Поле «" + field + "» має бути числом.");
        }
    }

    /** Сума для стовпця NUMERIC(7,2); null дозволено. */
    public static BigDecimal checkMoney(BigDecimal amount, String field) {
        if (amount == null) {
            return null;
        }
        if (amount.signum() < 0 || amount.compareTo(MAX_SALARY) > 0) {
            throw new ValidationException("Поле «" + field + "» має бути від 0 до " + MAX_SALARY + ".");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new ValidationException(
                    "Поле «" + field + "» може мати не більше двох знаків після коми.");
        }
        return amount;
    }

    public static LocalDate checkHireDate(LocalDate date) {
        if (date != null && date.isAfter(LocalDate.now())) {
            throw new ValidationException("Дата прийняття не може бути в майбутньому.");
        }
        return date;
    }

    public static void requireRange(BigDecimal min, BigDecimal max) {
        if (min != null && max != null && min.compareTo(max) > 0) {
            throw new ValidationException("Мінімальна зарплата не може перевищувати максимальну.");
        }
    }

    private static String limit(String text, String field, int maxLength) {
        if (text.length() > maxLength) {
            throw new ValidationException(
                    "Поле «" + field + "» довше за " + maxLength + " символів.");
        }
        return text;
    }
}
