package ua.sumdu.coursework.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidatorTest {

    @Test
    void acceptsNamesFromDatabase() {
        assertEquals("JACKIE CHAN", Validator.requireName(" JACKIE CHAN "));
        assertEquals("NEW GUY 1", Validator.requireName("NEW GUY 1"));
    }

    @Test
    void rejectsBadName() {
        assertThrows(ValidationException.class, () -> Validator.requireName("  "));
        assertThrows(ValidationException.class, () -> Validator.requireName("123"));
        assertThrows(ValidationException.class, () -> Validator.requireName("A".repeat(21)));
    }

    @Test
    void parsesAmountWithComma() {
        assertEquals(new BigDecimal("100.50"), Validator.parseAmount("100,50", "Зарплата"));
        assertNull(Validator.parseAmount("", "Зарплата"));
    }

    @Test
    void rejectsValuesThatDoNotFitColumns() {
        assertThrows(ValidationException.class,
                () -> Validator.checkMoney(new BigDecimal("100000"), "Зарплата"));
        assertThrows(ValidationException.class,
                () -> Validator.checkMoney(new BigDecimal("10.555"), "Зарплата"));
        assertThrows(ValidationException.class, () -> Validator.requireNumber(10000, "Номер", 9999));
        assertThrows(ValidationException.class, () -> Validator.parseAmount("abc", "Зарплата"));
    }

    @Test
    void rejectsFutureDateAndReversedRange() {
        assertThrows(ValidationException.class,
                () -> Validator.checkHireDate(LocalDate.now().plusDays(1)));
        assertThrows(ValidationException.class,
                () -> Validator.requireRange(BigDecimal.TEN, BigDecimal.ONE));
    }
}
