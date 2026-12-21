package com.giki.exam.exam;

import java.time.Instant;
import java.util.List;

/** Immutable examination with an opening time and a hard deadline. */
public final class Exam {
    private final String id;
    private final String title;
    private final List<Question> questions;
    private final Instant startTime;
    private final Instant deadline;

    public Exam(String id, String title, List<Question> questions, Instant startTime, Instant deadline) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Exam ID is required.");
        }
        if (questions == null || questions.isEmpty()) {
            throw new IllegalArgumentException("An exam needs at least one question.");
        }
        if (startTime == null || deadline == null || !deadline.isAfter(startTime)) {
            throw new IllegalArgumentException("Deadline must be after the start time.");
        }
        this.id = id;
        this.title = title;
        this.questions = List.copyOf(questions);
        this.startTime = startTime;
        this.deadline = deadline;
    }

    /** Open from the start time up to and including the deadline. */
    public boolean isOpenAt(Instant time) {
        return !time.isBefore(startTime) && !time.isAfter(deadline);
    }

    public boolean isPastDeadline(Instant time) {
        return time.isAfter(deadline);
    }

    public double totalMarks() {
        return questions.stream().mapToDouble(Question::marks).sum();
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public List<Question> getQuestions() { return questions; }
    public Instant getStartTime() { return startTime; }
    public Instant getDeadline() { return deadline; }
}
