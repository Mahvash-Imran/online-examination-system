package com.giki.exam.submission;

import com.giki.exam.evaluation.AnswerEvaluator;
import com.giki.exam.exam.Exam;
import com.giki.exam.exam.ExamService;
import com.giki.exam.result.ResultService;
import com.giki.exam.student.StudentService;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Submission processing module.
 * Fast checks (student, exam, session, deadline, duplicate) run immediately (fail fast);
 * evaluation and result generation run asynchronously with CompletableFuture on a thread pool.
 * A Semaphore limits how many evaluations run at once (e.g. AI model capacity).
 */
public class SubmissionService {
    private static final Logger LOG = Logger.getLogger(SubmissionService.class.getName());

    private final StudentService studentService;
    private final ExamService examService;
    private final AnswerEvaluator evaluator;
    private final ResultService resultService;
    private final Clock clock;
    private final ExecutorService evaluationPool;
    private final Semaphore evaluationSlots;
    private final DuplicateSubmissionGuard duplicateGuard = new DuplicateSubmissionGuard();
    private final AtomicInteger activeEvaluations = new AtomicInteger();
    private final AtomicInteger peakEvaluations = new AtomicInteger();

    public SubmissionService(StudentService studentService, ExamService examService,
                             AnswerEvaluator evaluator, ResultService resultService, Clock clock,
                             ExecutorService evaluationPool, int maxConcurrentEvaluations) {
        if (maxConcurrentEvaluations <= 0) {
            throw new IllegalArgumentException("At least one evaluation slot is required.");
        }
        this.studentService = studentService;
        this.examService = examService;
        this.evaluator = evaluator;
        this.resultService = resultService;
        this.clock = clock;
        this.evaluationPool = evaluationPool;
        this.evaluationSlots = new Semaphore(maxConcurrentEvaluations);
    }

    public CompletableFuture<SubmissionOutcome> submit(Submission submission) {
        Instant receivedAt = clock.instant();
        Optional<String> invalidReason = validate(submission);
        if (invalidReason.isPresent()) {
            return reject(submission, SubmissionStatus.INVALID, invalidReason.get());
        }
        Exam exam = examService.findExam(submission.examId()).orElseThrow();
        if (exam.isPastDeadline(receivedAt)) {
            return reject(submission, SubmissionStatus.LATE,
                    "Received " + receivedAt + " after deadline " + exam.getDeadline());
        }
        if (!duplicateGuard.tryRegister(submission.studentId(), submission.examId())) {
            return reject(submission, SubmissionStatus.DUPLICATE, "Answers were already submitted");
        }
        return CompletableFuture
                .supplyAsync(() -> evaluateWithPermit(exam, submission), evaluationPool)
                .thenApply(score -> resultService.recordResult(submission.studentId(), exam, score))
                .thenApply(result -> SubmissionOutcome.accepted(submission, result))
                .exceptionally(error -> handleFailure(submission, error));
    }

    private Optional<String> validate(Submission submission) {
        if (!studentService.isRegistered(submission.studentId())) {
            return Optional.of("Unknown student " + submission.studentId());
        }
        if (examService.findExam(submission.examId()).isEmpty()) {
            return Optional.of("Unknown exam " + submission.examId());
        }
        if (!examService.hasSession(submission.studentId(), submission.examId())) {
            return Optional.of("No exam session was started");
        }
        if (submission.answers().isEmpty()) {
            return Optional.of("Answer sheet is empty");
        }
        return Optional.empty();
    }

    private double evaluateWithPermit(Exam exam, Submission submission) {
        boolean acquired = false;
        try {
            evaluationSlots.acquire();
            acquired = true;
            peakEvaluations.accumulateAndGet(activeEvaluations.incrementAndGet(), Math::max);
            return evaluator.evaluate(exam, submission.answers());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for an evaluation slot", e);
        } finally {
            if (acquired) {
                activeEvaluations.decrementAndGet();
                evaluationSlots.release();
            }
        }
    }

    private SubmissionOutcome handleFailure(Submission submission, Throwable error) {
        duplicateGuard.release(submission.studentId(), submission.examId());
        Throwable cause = error.getCause() != null ? error.getCause() : error;
        LOG.log(Level.WARNING, "Evaluation failed for {0}: {1}",
                new Object[] {submission.studentId(), cause.getMessage()});
        return SubmissionOutcome.rejected(submission, SubmissionStatus.FAILED, cause.getMessage());
    }

    private static CompletableFuture<SubmissionOutcome> reject(Submission submission,
                                                               SubmissionStatus status, String message) {
        return CompletableFuture.completedFuture(SubmissionOutcome.rejected(submission, status, message));
    }

    /** Highest number of evaluations that ran at the same time (never above the semaphore limit). */
    public int peakConcurrentEvaluations() {
        return peakEvaluations.get();
    }
}
