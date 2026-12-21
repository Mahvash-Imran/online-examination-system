package com.giki.exam.submission;

import java.util.Map;

/** Immutable answer sheet: question ID mapped to the student's answer. */
public record Submission(String studentId, String examId, Map<String, String> answers) {
    public Submission {
        if (studentId == null || studentId.isBlank() || examId == null || examId.isBlank()) {
            throw new IllegalArgumentException("Student ID and exam ID are required.");
        }
        answers = answers == null ? Map.of() : Map.copyOf(answers);
    }
}
