package com.giki.exam.exam;

import java.util.List;

/**
 * Immutable exam question.
 * MULTIPLE_CHOICE uses correctAnswer; SHORT_ANSWER is marked by the AI evaluator using keywords.
 */
public record Question(String id, String text, QuestionType type,
                       String correctAnswer, List<String> keywords, double marks) {
    public Question {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Question ID is required.");
        }
        if (type == null) {
            throw new IllegalArgumentException("Question type is required.");
        }
        if (marks <= 0) {
            throw new IllegalArgumentException("Marks must be greater than zero.");
        }
        keywords = keywords == null ? List.of() : List.copyOf(keywords);
        if (type == QuestionType.MULTIPLE_CHOICE && (correctAnswer == null || correctAnswer.isBlank())) {
            throw new IllegalArgumentException("A multiple-choice question needs a correct answer.");
        }
        if (type == QuestionType.SHORT_ANSWER && keywords.isEmpty()) {
            throw new IllegalArgumentException("A short-answer question needs marking keywords.");
        }
    }

    public static Question multipleChoice(String id, String text, String correctAnswer, double marks) {
        return new Question(id, text, QuestionType.MULTIPLE_CHOICE, correctAnswer, List.of(), marks);
    }

    public static Question shortAnswer(String id, String text, List<String> keywords, double marks) {
        return new Question(id, text, QuestionType.SHORT_ANSWER, null, keywords, marks);
    }
}
