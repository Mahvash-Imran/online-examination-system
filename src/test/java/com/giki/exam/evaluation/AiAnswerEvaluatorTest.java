package com.giki.exam.evaluation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.giki.exam.exam.Question;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

class AiAnswerEvaluatorTest {
    private final AiAnswerEvaluator evaluator = new AiAnswerEvaluator(Duration.ZERO);
    private final Question mcq = Question.multipleChoice("Q1", "Async class?", "CompletableFuture", 4);
    private final Question shortAnswer =
            Question.shortAnswer("Q2", "TDD phases?", List.of("red", "green", "refactor"), 6);

    @Test
    void correctMultipleChoiceGetsFullMarks() {
        assertEquals(4, evaluator.scoreAnswer(mcq, "CompletableFuture"), 0.001);
    }

    @Test
    void multipleChoiceIgnoresCaseAndSpaces() {
        assertEquals(4, evaluator.scoreAnswer(mcq, "  completablefuture "), 0.001);
    }

    @Test
    void wrongMultipleChoiceGetsZero() {
        assertEquals(0, evaluator.scoreAnswer(mcq, "Thread"), 0.001);
    }

    @Test
    void shortAnswerWithAllKeyConceptsGetsFullMarks() {
        assertEquals(6, evaluator.scoreAnswer(shortAnswer, "Red, Green, Refactor"), 0.001);
    }

    @Test
    void shortAnswerGetsPartialCredit() {
        assertEquals(4, evaluator.scoreAnswer(shortAnswer, "red then green"), 0.001);
    }

    @Test
    void missingAnswerGetsZero() {
        assertEquals(0, evaluator.scoreAnswer(shortAnswer, null), 0.001);
        assertEquals(0, evaluator.scoreAnswer(mcq, "   "), 0.001);
    }

    @Test
    void negativeLatencyIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new AiAnswerEvaluator(Duration.ofMillis(-1)));
    }
}
