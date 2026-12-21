package com.giki.exam.pipeline;

import com.giki.exam.submission.Submission;
import com.giki.exam.submission.SubmissionOutcome;
import com.giki.exam.submission.SubmissionService;
import com.giki.exam.util.NamedThreadFactory;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Producer-Consumer: students (producers) put answer sheets into a bounded BlockingQueue;
 * a fixed pool of consumer threads takes them and hands them to the SubmissionService.
 * put() waits when the queue is full; take() waits when it is empty.
 */
public class SubmissionPipeline {
    private static final Submission POISON_PILL = new Submission("STOP", "STOP", Map.of());

    private final SubmissionService submissionService;
    private final BlockingQueue<Submission> queue;
    private final ExecutorService consumers;
    private final int consumerCount;
    private final List<CompletableFuture<SubmissionOutcome>> futures =
            Collections.synchronizedList(new ArrayList<>());
    private final AtomicBoolean accepting = new AtomicBoolean(true);

    public SubmissionPipeline(SubmissionService submissionService, int queueCapacity, int consumerCount) {
        if (queueCapacity <= 0 || consumerCount <= 0) {
            throw new IllegalArgumentException("Queue capacity and consumer count must be positive.");
        }
        this.submissionService = submissionService;
        this.queue = new LinkedBlockingQueue<>(queueCapacity);
        this.consumerCount = consumerCount;
        this.consumers = Executors.newFixedThreadPool(consumerCount, new NamedThreadFactory("submission-consumer"));
        for (int i = 0; i < consumerCount; i++) {
            consumers.execute(this::consume);
        }
    }

    /** Producer side: called by many student threads at the same time. */
    public void submit(Submission submission) throws InterruptedException {
        if (!accepting.get()) {
            throw new IllegalStateException("Pipeline is closed");
        }
        queue.put(submission);
    }

    private void consume() {
        try {
            while (true) {
                Submission submission = queue.take();
                if (submission == POISON_PILL) {
                    return;
                }
                futures.add(submissionService.submit(submission));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Stops the consumers after the queue drains, then waits for every evaluation to finish. */
    public List<SubmissionOutcome> finishAndCollect(Duration timeout) throws InterruptedException {
        accepting.set(false);
        for (int i = 0; i < consumerCount; i++) {
            queue.put(POISON_PILL);
        }
        consumers.shutdown();
        if (!consumers.awaitTermination(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
            consumers.shutdownNow();
            throw new IllegalStateException("Consumers did not finish within " + timeout);
        }
        List<CompletableFuture<SubmissionOutcome>> snapshot;
        synchronized (futures) {
            snapshot = new ArrayList<>(futures);
        }
        CompletableFuture.allOf(snapshot.toArray(new CompletableFuture<?>[0])).join();
        return snapshot.stream().map(CompletableFuture::join).toList();
    }
}
