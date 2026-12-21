package com.giki.exam.result;

/** Immutable examination result. */
public record Result(String studentId, String examId, double score, double totalMarks,
                     double percentage, Grade grade) {
}
