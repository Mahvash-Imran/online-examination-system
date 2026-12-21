package com.giki.exam.pipeline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.giki.exam.submission.Submission;
import com.giki.exam.submission.SubmissionOutcome;
import com.giki.exam.submission.SubmissionStatus;
import com.giki.exam.support.TestFixture;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SubmissionPipelineTest {
    private static final int STUDENTS = 50;
    private TestFixture fx;

    @BeforeEach
    void setUp() {
        fx = new TestFixture(3, Duration.ofMillis(2));
        for (int i = 1; i <= STUDENTS; i++) {
            fx.enrol(String.format("S%03d", i));
        }
    }

    @AfterEach
    void tearDown() throws InterruptedException {
        fx.shutdown();
    }

    @Test
    void producersAndConsumersProcessEverySubmissionOnce() throws Exception {
        SubmissionPipeline pipeline = new SubmissionPipeline(fx.submissions, 5, 4);
        ExecutorService producers = Executors.newFixedThreadPool(6);
        for (int i = 1; i <= STUDENTS; i++) {
            Submission sheet = new Submission(String.format("S%03d", i), TestFixture.EXAM_ID,
                    TestFixture.HALF_CORRECT);
            producers.execute(() -> put(pipeline, sheet));
            if (i % 10 == 0) {
                producers.execute(() -> put(pipeline, sheet));
            }
        }
        producers.shutdown();
        producers.awaitTermination(10, TimeUnit.SECONDS);

        List<SubmissionOutcome> outcomes = pipeline.finishAndCollect(Duration.ofSeconds(10));

        assertEquals(STUDENTS + 5, outcomes.size());
        assertEquals(STUDENTS, count(outcomes, SubmissionStatus.ACCEPTED));
        assertEquals(5, count(outcomes, SubmissionStatus.DUPLICATE));
        assertEquals(STUDENTS, fx.results.resultsForExam(TestFixture.EXAM_ID).size());
        assertEquals(60.0, fx.results.averagePercentage(TestFixture.EXAM_ID), 0.001);
    }

    @Test
    void pipelineRejectsSubmissionsAfterItIsClosed() throws Exception {
        SubmissionPipeline pipeline = new SubmissionPipeline(fx.submissions, 5, 2);
        pipeline.finishAndCollect(Duration.ofSeconds(5));
        Submission late = new Submission("S001", TestFixture.EXAM_ID, Map.of("Q1", "x"));
        assertThrows(IllegalStateException.class, () -> pipeline.submit(late));
    }

    private static void put(SubmissionPipeline pipeline, Submission sheet) {
        try {
            pipeline.submit(sheet);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static long count(List<SubmissionOutcome> outcomes, SubmissionStatus status) {
        return outcomes.stream().filter(outcome -> outcome.status() == status).count();
    }
}
