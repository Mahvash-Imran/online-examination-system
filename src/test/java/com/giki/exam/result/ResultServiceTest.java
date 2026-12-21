package com.giki.exam.result;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.giki.exam.support.TestFixture;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ResultServiceTest {
    private TestFixture fx;
    private ResultService results;

    @BeforeEach
    void setUp() {
        fx = new TestFixture();
        results = fx.results;
    }

    @AfterEach
    void tearDown() throws InterruptedException {
        fx.shutdown();
    }

    @Test
    void shouldCalculatePercentageAndGrade() {
        Result result = results.recordResult("S001", fx.exam, 17);
        assertEquals(20.0, result.totalMarks(), 0.001);
        assertEquals(85.0, result.percentage(), 0.001);
        assertEquals(Grade.A, result.grade());
    }

    @Test
    void shouldRoundPercentageToTwoDecimals() {
        assertEquals(66.67, results.recordResult("S001", fx.exam, 13.3333).percentage(), 0.001);
    }

    @Test
    void shouldGiveFForZeroScore() {
        assertEquals(Grade.F, results.recordResult("S001", fx.exam, 0).grade());
    }

    @Test
    void shouldRejectScoreAboveTotal() {
        assertThrows(IllegalArgumentException.class, () -> results.recordResult("S001", fx.exam, 20.5));
    }

    @Test
    void shouldRejectNegativeScore() {
        assertThrows(IllegalArgumentException.class, () -> results.recordResult("S001", fx.exam, -1));
    }

    @Test
    void shouldNotAllowTwoResultsForSameStudent() {
        results.recordResult("S001", fx.exam, 10);
        assertThrows(IllegalStateException.class, () -> results.recordResult("S001", fx.exam, 12));
    }

    @Test
    void shouldRankResultsByScoreDescending() {
        results.recordResult("S001", fx.exam, 10);
        results.recordResult("S002", fx.exam, 18);
        results.recordResult("S003", fx.exam, 14);
        List<Result> ranked = results.resultsForExam(TestFixture.EXAM_ID);
        assertEquals("S002", ranked.get(0).studentId());
        assertEquals("S003", ranked.get(1).studentId());
        assertEquals("S001", ranked.get(2).studentId());
    }

    @Test
    void shouldCalculateClassAverage() {
        results.recordResult("S001", fx.exam, 10);
        results.recordResult("S002", fx.exam, 20);
        assertEquals(75.0, results.averagePercentage(TestFixture.EXAM_ID), 0.001);
    }
}
