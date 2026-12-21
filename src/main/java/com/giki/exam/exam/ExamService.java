package com.giki.exam.exam;

import com.giki.exam.student.StudentService;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Examination management module: exams and exam sessions. Thread-safe. */
public class ExamService {
    private final Map<String, Exam> exams = new ConcurrentHashMap<>();
    private final Map<String, ExamSession> sessions = new ConcurrentHashMap<>();
    private final StudentService studentService;
    private final Clock clock;

    public ExamService(StudentService studentService, Clock clock) {
        this.studentService = studentService;
        this.clock = clock;
    }

    public Exam createExam(String id, String title, List<Question> questions, Instant start, Instant deadline) {
        Exam exam = new Exam(id, title, questions, start, deadline);
        if (exams.putIfAbsent(id, exam) != null) {
            throw new IllegalArgumentException("Exam already exists: " + id);
        }
        return exam;
    }

    public Optional<Exam> findExam(String examId) {
        return Optional.ofNullable(examId == null ? null : exams.get(examId));
    }

    /** Starts (or returns the existing) session. Fails fast if the student or exam is unknown or closed. */
    public ExamSession startSession(String studentId, String examId) {
        if (!studentService.isRegistered(studentId)) {
            throw new IllegalArgumentException("Unknown student: " + studentId);
        }
        Exam exam = findExam(examId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown exam: " + examId));
        Instant now = clock.instant();
        if (!exam.isOpenAt(now)) {
            throw new IllegalStateException("Exam " + examId + " is not open at " + now);
        }
        return sessions.computeIfAbsent(ExamSession.key(studentId, examId),
                key -> new ExamSession(studentId, examId, now));
    }

    public boolean hasSession(String studentId, String examId) {
        return sessions.containsKey(ExamSession.key(studentId, examId));
    }
}
