package com.giki.exam.submission;

import com.giki.exam.result.Result;
import java.util.Optional;

/** What happened to one submission. result is present only when ACCEPTED. */
public record SubmissionOutcome(String studentId, String examId, SubmissionStatus status,
                                String message, Result result) {

    static SubmissionOutcome accepted(Submission submission, Result result) {
        return new SubmissionOutcome(submission.studentId(), submission.examId(),
                SubmissionStatus.ACCEPTED, "Evaluated by " + Thread.currentThread().getName(), result);
    }

    static SubmissionOutcome rejected(Submission submission, SubmissionStatus status, String message) {
        return new SubmissionOutcome(submission.studentId(), submission.examId(), status, message, null);
    }

    public Optional<Result> resultIfAccepted() {
        return Optional.ofNullable(result);
    }
}
