package com.giki.exam.evaluation;

import com.giki.exam.exam.Question;
import com.giki.exam.exam.QuestionType;
import java.time.Duration;
import java.util.Locale;

/**
 * Simulated AI evaluator.
 * Multiple choice: exact match (case/space-insensitive).
 * Short answer: partial credit = marks x (matched key concepts / total key concepts).
 * The configurable latency stands in for the time a real AI model call would take.
 */
public class AiAnswerEvaluator implements AnswerEvaluator {
    private final Duration modelLatency;

    public AiAnswerEvaluator(Duration modelLatency) {
        if (modelLatency == null || modelLatency.isNegative()) {
            throw new IllegalArgumentException("Model latency must be zero or positive.");
        }
        this.modelLatency = modelLatency;
    }

    @Override
    public double scoreAnswer(Question question, String answer) {
        simulateModelLatency();
        if (answer == null || answer.isBlank()) {
            return 0;
        }
        String normalized = normalize(answer);
        if (question.type() == QuestionType.MULTIPLE_CHOICE) {
            return normalized.equals(normalize(question.correctAnswer())) ? question.marks() : 0;
        }
        long matched = question.keywords().stream()
                .map(AiAnswerEvaluator::normalize)
                .filter(normalized::contains)
                .count();
        return question.marks() * matched / question.keywords().size();
    }

    private static String normalize(String text) {
        return text.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    private void simulateModelLatency() {
        if (modelLatency.isZero()) {
            return;
        }
        try {
            Thread.sleep(modelLatency.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Answer evaluation was interrupted", e);
        }
    }
}
