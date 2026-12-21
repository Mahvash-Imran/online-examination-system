package com.giki.exam.support;

import com.giki.exam.evaluation.AiAnswerEvaluator;
import com.giki.exam.exam.Exam;
import com.giki.exam.exam.ExamService;
import com.giki.exam.exam.Question;
import com.giki.exam.result.GradeCalculator;
import com.giki.exam.result.ResultService;
import com.giki.exam.student.StudentService;
import com.giki.exam.submission.SubmissionService;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** Builds a fresh system for each test: exam "EX1" (20 marks) open from T0 to T0 + 60 minutes. */
public class TestFixture {
    public static final Instant T0 = Instant.parse("2026-12-21T09:00:00Z");
    public static final Instant DEADLINE = T0.plus(Duration.ofMinutes(60));
    public static final String EXAM_ID = "EX1";
    public static final Map<String, String> ALL_CORRECT = Map.of(
            "Q1", "CompletableFuture", "Q2", "take", "Q3", "red green refactor");
    public static final Map<String, String> HALF_CORRECT = Map.of(
            "Q1", "CompletableFuture", "Q2", "poll", "Q3", "red and green");

    public final MutableClock clock = new MutableClock(T0.plusSeconds(60));
    public final StudentService students = new StudentService();
    public final ExamService exams = new ExamService(students, clock);
    public final ResultService results = new ResultService(new GradeCalculator());
    public final ExecutorService evaluationPool = Executors.newFixedThreadPool(8);
    public final SubmissionService submissions;
    public final Exam exam;

    public TestFixture(int evaluationSlots, Duration modelLatency) {
        submissions = new SubmissionService(students, exams, new AiAnswerEvaluator(modelLatency), results,
                clock, evaluationPool, evaluationSlots);
        exam = exams.createExam(EXAM_ID, "Test exam", List.of(
                Question.multipleChoice("Q1", "Async result class?", "CompletableFuture", 8),
                Question.multipleChoice("Q2", "Queue method that waits when empty?", "take", 6),
                Question.shortAnswer("Q3", "TDD phases?", List.of("red", "green", "refactor"), 6)),
                T0, DEADLINE);
    }

    public TestFixture() {
        this(4, Duration.ZERO);
    }

    /** Registers the student and starts the exam session. */
    public void enrol(String studentId) {
        students.register(studentId, "Student " + studentId);
        exams.startSession(studentId, EXAM_ID);
    }

    public void shutdown() throws InterruptedException {
        evaluationPool.shutdown();
        evaluationPool.awaitTermination(5, TimeUnit.SECONDS);
    }
}
