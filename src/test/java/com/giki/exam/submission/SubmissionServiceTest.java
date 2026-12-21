package com.giki.exam.submission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.giki.exam.result.Grade;
import com.giki.exam.result.Result;
import com.giki.exam.support.TestFixture;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SubmissionServiceTest {
    private TestFixture fx;

    @BeforeEach
    void setUp() {
        fx = new TestFixture();
        fx.enrol("S001");
    }

    @AfterEach
    void tearDown() throws InterruptedException {
        fx.shutdown();
    }

    private SubmissionOutcome submit(String studentId, Map<String, String> answers) {
        return fx.submissions.submit(new Submission(studentId, TestFixture.EXAM_ID, answers)).join();
    }

    // ---------- Valid submissions ----------
    @Test
    void validSubmissionIsAcceptedAndEvaluated() {
        SubmissionOutcome outcome = submit("S001", TestFixture.ALL_CORRECT);
        assertEquals(SubmissionStatus.ACCEPTED, outcome.status());
        Result result = outcome.resultIfAccepted().orElseThrow();
        assertEquals(20.0, result.score(), 0.001);
        assertEquals(Grade.A, result.grade());
    }

    @Test
    void acceptedSubmissionStoresResult() {
        submit("S001", TestFixture.HALF_CORRECT);
        assertTrue(fx.results.findResult("S001", TestFixture.EXAM_ID).isPresent());
    }

    // ---------- Duplicate submissions ----------
    @Test
    void secondSubmissionBySameStudentIsDuplicate() {
        submit("S001", TestFixture.ALL_CORRECT);
        SubmissionOutcome second = submit("S001", TestFixture.HALF_CORRECT);
        assertEquals(SubmissionStatus.DUPLICATE, second.status());
    }

    @Test
    void duplicateDoesNotOverwriteFirstResult() {
        submit("S001", TestFixture.ALL_CORRECT);
        submit("S001", TestFixture.HALF_CORRECT);
        assertEquals(20.0, fx.results.findResult("S001", TestFixture.EXAM_ID).orElseThrow().score(), 0.001);
    }

    @Test
    void simultaneousSubmissionsBySameStudentAcceptExactlyOne() throws Exception {
        int attempts = 20;
        ExecutorService students = Executors.newFixedThreadPool(attempts);
        CountDownLatch startTogether = new CountDownLatch(1);
        List<Future<CompletableFuture<SubmissionOutcome>>> calls = new ArrayList<>();
        for (int i = 0; i < attempts; i++) {
            calls.add(students.submit(() -> {
                startTogether.await();
                return fx.submissions.submit(new Submission("S001", TestFixture.EXAM_ID, TestFixture.ALL_CORRECT));
            }));
        }
        startTogether.countDown();
        int accepted = 0;
        int duplicates = 0;
        for (Future<CompletableFuture<SubmissionOutcome>> call : calls) {
            SubmissionStatus status = call.get(5, TimeUnit.SECONDS).join().status();
            if (status == SubmissionStatus.ACCEPTED) {
                accepted++;
            } else if (status == SubmissionStatus.DUPLICATE) {
                duplicates++;
            }
        }
        students.shutdown();
        assertEquals(1, accepted);
        assertEquals(attempts - 1, duplicates);
    }

    // ---------- Examination deadlines ----------
    @Test
    void submissionAfterDeadlineIsLate() {
        fx.clock.setInstant(TestFixture.DEADLINE.plusSeconds(1));
        SubmissionOutcome outcome = submit("S001", TestFixture.ALL_CORRECT);
        assertEquals(SubmissionStatus.LATE, outcome.status());
        assertFalse(fx.results.findResult("S001", TestFixture.EXAM_ID).isPresent());
    }

    @Test
    void submissionExactlyAtDeadlineIsAccepted() {
        fx.clock.setInstant(TestFixture.DEADLINE);
        assertEquals(SubmissionStatus.ACCEPTED, submit("S001", TestFixture.ALL_CORRECT).status());
    }

    @Test
    void submissionOneSecondBeforeDeadlineIsAccepted() {
        fx.clock.setInstant(TestFixture.DEADLINE.minusSeconds(1));
        assertEquals(SubmissionStatus.ACCEPTED, submit("S001", TestFixture.ALL_CORRECT).status());
    }

    @Test
    void retryAfterDeadlineIsStillLate() {
        fx.clock.setInstant(TestFixture.DEADLINE.plus(Duration.ofMinutes(5)));
        submit("S001", TestFixture.ALL_CORRECT);
        assertEquals(SubmissionStatus.LATE, submit("S001", TestFixture.ALL_CORRECT).status());
    }

    // ---------- Invalid submissions ----------
    @Test
    void unknownStudentIsInvalid() {
        assertEquals(SubmissionStatus.INVALID, submit("S999", TestFixture.ALL_CORRECT).status());
    }

    @Test
    void studentWithoutSessionIsInvalid() {
        fx.students.register("S002", "No Session");
        assertEquals(SubmissionStatus.INVALID, submit("S002", TestFixture.ALL_CORRECT).status());
    }

    @Test
    void emptyAnswerSheetIsInvalid() {
        assertEquals(SubmissionStatus.INVALID, submit("S001", Map.of()).status());
    }

    // ---------- Semaphore ----------
    @Test
    void semaphoreLimitsParallelEvaluations() throws Exception {
        TestFixture limited = new TestFixture(2, Duration.ofMillis(20));
        List<CompletableFuture<SubmissionOutcome>> futures = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            String id = "P" + i;
            limited.enrol(id);
            futures.add(limited.submissions.submit(new Submission(id, TestFixture.EXAM_ID, TestFixture.ALL_CORRECT)));
        }
        futures.forEach(CompletableFuture::join);
        limited.shutdown();
        assertTrue(limited.submissions.peakConcurrentEvaluations() <= 2);
        assertEquals(10, limited.results.resultsForExam(TestFixture.EXAM_ID).size());
    }
}
