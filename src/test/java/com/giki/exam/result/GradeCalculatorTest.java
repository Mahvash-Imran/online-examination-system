package com.giki.exam.result;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Written FIRST (Red-Green-Refactor). Boundary-value analysis on every grade band. */
class GradeCalculatorTest {
    private GradeCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new GradeCalculator();
    }

    @Test
    void shouldGiveAForFullMarks() {
        assertEquals(Grade.A, calculator.gradeFor(100));
    }

    @Test
    void shouldGiveAAtExactly85() {
        assertEquals(Grade.A, calculator.gradeFor(85));
    }

    @Test
    void shouldGiveBJustBelow85() {
        assertEquals(Grade.B, calculator.gradeFor(84.99));
    }

    @Test
    void shouldGiveBAtExactly70() {
        assertEquals(Grade.B, calculator.gradeFor(70));
    }

    @Test
    void shouldGiveCJustBelow70() {
        assertEquals(Grade.C, calculator.gradeFor(69.99));
    }

    @Test
    void shouldGiveCAtExactly55() {
        assertEquals(Grade.C, calculator.gradeFor(55));
    }

    @Test
    void shouldGiveDAtExactly40() {
        assertEquals(Grade.D, calculator.gradeFor(40));
    }

    @Test
    void shouldGiveFJustBelow40() {
        assertEquals(Grade.F, calculator.gradeFor(39.99));
    }

    @Test
    void shouldGiveFForZero() {
        assertEquals(Grade.F, calculator.gradeFor(0));
    }

    @Test
    void shouldRejectNegativePercentage() {
        assertThrows(IllegalArgumentException.class, () -> calculator.gradeFor(-1));
    }

    @Test
    void shouldRejectPercentageAbove100() {
        assertThrows(IllegalArgumentException.class, () -> calculator.gradeFor(100.01));
    }
}
