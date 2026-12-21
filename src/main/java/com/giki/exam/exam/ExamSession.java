package com.giki.exam.exam;

import java.time.Instant;

/** A student's attempt window for one exam. */
public record ExamSession(String studentId, String examId, Instant startedAt) {

    public static String key(String studentId, String examId) {
        return studentId + "::" + examId;
    }
}
