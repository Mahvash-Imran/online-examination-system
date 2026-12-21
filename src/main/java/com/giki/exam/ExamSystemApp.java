package com.giki.exam;

import com.giki.exam.evaluation.AiAnswerEvaluator;
import com.giki.exam.exam.Exam;
import com.giki.exam.exam.ExamService;
import com.giki.exam.exam.Question;
import com.giki.exam.pipeline.SubmissionPipeline;
import com.giki.exam.result.GradeCalculator;
import com.giki.exam.result.Result;
import com.giki.exam.result.ResultService;
import com.giki.exam.student.StudentService;
import com.giki.exam.submission.Submission;
import com.giki.exam.submission.SubmissionOutcome;
import com.giki.exam.submission.SubmissionService;
import com.giki.exam.submission.SubmissionStatus;
import com.giki.exam.util.NamedThreadFactory;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

/** Demonstrates concurrent examination submission processing end to end. */
public final class ExamSystemApp {
    private static final int STUDENT_COUNT = 30;
    private static final int DUPLICATE_ATTEMPTS = 5;
    private static final int PRODUCER_THREADS = 3;
    private static final int CONSUMER_THREADS = 4;
    private static final int EVALUATION_THREADS = 6;
    private static final int EVALUATION_SLOTS = 3;
    private static final int QUEUE_CAPACITY = 10;
    private static final Duration MODEL_LATENCY = Duration.ofMillis(40);
    private static final String FINAL_EXAM = "SE423-FINAL";
    private static final String QUIZ = "SE423-QUIZ";

    private ExamSystemApp() {
    }

    public static void main(String[] args) throws InterruptedException {
        System.setProperty("java.util.logging.SimpleFormatter.format", "%5$s%n");
        Logger log = Logger.getLogger(ExamSystemApp.class.getName());

        Clock clock = Clock.systemUTC();
        StudentService students = new StudentService();
        ExamService exams = new ExamService(students, clock);
        ResultService results = new ResultService(new GradeCalculator());
        ExecutorService evaluationPool =
                Executors.newFixedThreadPool(EVALUATION_THREADS, new NamedThreadFactory("evaluator"));
        SubmissionService submissions = new SubmissionService(students, exams,
                new AiAnswerEvaluator(MODEL_LATENCY), results, clock, evaluationPool, EVALUATION_SLOTS);

        Instant now = clock.instant();
        List<Question> questions = sampleQuestions();
        Exam exam = exams.createExam(FINAL_EXAM, "SE423 Final Lab Exam", questions,
                now.minusSeconds(60), now.plus(Duration.ofMinutes(30)));
        for (int i = 1; i <= STUDENT_COUNT; i++) {
            String id = String.format("S%03d", i);
            students.register(id, "Student " + i);
            exams.startSession(id, FINAL_EXAM);
        }
        log.info(() -> "=== AI-Based Online Examination System ===");
        log.info(() -> String.format("Exam %s: %d questions, %.0f marks, deadline %s",
                exam.getId(), questions.size(), exam.totalMarks(), exam.getDeadline()));
        log.info(() -> String.format("%d students | %d producers | %d consumers | %d evaluator threads | "
                + "%d evaluation permits | queue %d%n", STUDENT_COUNT, PRODUCER_THREADS, CONSUMER_THREADS,
                EVALUATION_THREADS, EVALUATION_SLOTS, QUEUE_CAPACITY));

        SubmissionPipeline pipeline = new SubmissionPipeline(submissions, QUEUE_CAPACITY, CONSUMER_THREADS);
        List<Submission> sheets = buildSubmissions(questions);
        long start = System.nanoTime();
        ExecutorService producers =
                Executors.newFixedThreadPool(PRODUCER_THREADS, new NamedThreadFactory("student-producer"));
        for (Submission sheet : sheets) {
            producers.execute(() -> submitQuietly(pipeline, sheet));
        }
        producers.shutdown();
        if (!producers.awaitTermination(30, TimeUnit.SECONDS)) {
            producers.shutdownNow();
        }
        List<SubmissionOutcome> outcomes = pipeline.finishAndCollect(Duration.ofSeconds(30));
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;

        printOutcomes(log, outcomes);
        printResults(log, results, exam);
        long sequentialEstimate = (long) STUDENT_COUNT * questions.size() * MODEL_LATENCY.toMillis();
        log.info(() -> String.format("%nSubmissions received: %d | processing time: %d ms "
                + "(sequential estimate %d ms) | peak parallel evaluations: %d (limit %d)",
                outcomes.size(), elapsedMs, sequentialEstimate,
                submissions.peakConcurrentEvaluations(), EVALUATION_SLOTS));

        demonstrateDeadline(log, exams, submissions, clock, questions);
        evaluationPool.shutdown();
        if (!evaluationPool.awaitTermination(10, TimeUnit.SECONDS)) {
            evaluationPool.shutdownNow();
        }
    }

    private static List<Question> sampleQuestions() {
        return List.of(
                Question.multipleChoice("Q1", "Which class runs a task asynchronously and returns a result?",
                        "CompletableFuture", 4),
                Question.multipleChoice("Q2", "Which queue method waits when the queue is empty?", "take", 4),
                Question.multipleChoice("Q3", "Which tool runs the CI pipeline in this project?",
                        "GitHub Actions", 4),
                Question.shortAnswer("Q4", "Why is a lock needed to prevent duplicate submissions?",
                        List.of("race condition", "atomic", "check"), 4),
                Question.shortAnswer("Q5", "Name the three TDD phases.", List.of("red", "green", "refactor"), 4));
    }

    /** Each student answers with a different level of accuracy; some students press Submit twice. */
    private static List<Submission> buildSubmissions(List<Question> questions) {
        Random random = new Random(2023294);
        List<Submission> sheets = new ArrayList<>();
        for (int i = 1; i <= STUDENT_COUNT; i++) {
            Map<String, String> answers = new HashMap<>();
            answers.put("Q1", random.nextInt(10) < 8 ? "CompletableFuture" : "Thread");
            answers.put("Q2", random.nextInt(10) < 7 ? "take" : "poll");
            answers.put("Q3", random.nextInt(10) < 9 ? "github actions" : "Jenkins");
            answers.put("Q4", random.nextBoolean()
                    ? "Without it there is a race condition; the check and add must be atomic"
                    : "To avoid a race condition");
            answers.put("Q5", random.nextInt(10) < 6 ? "Red, Green, Refactor" : "Red then green");
            Submission sheet = new Submission(String.format("S%03d", i), FINAL_EXAM, answers);
            sheets.add(sheet);
            if (i <= DUPLICATE_ATTEMPTS) {
                sheets.add(sheet);
            }
        }
        sheets.add(new Submission("S999", FINAL_EXAM, Map.of("Q1", "CompletableFuture")));
        return sheets;
    }

    private static void submitQuietly(SubmissionPipeline pipeline, Submission sheet) {
        try {
            pipeline.submit(sheet);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void printOutcomes(Logger log, List<SubmissionOutcome> outcomes) {
        Map<SubmissionStatus, Integer> counts = new EnumMap<>(SubmissionStatus.class);
        outcomes.forEach(outcome -> counts.merge(outcome.status(), 1, Integer::sum));
        log.info(() -> "Submission outcomes: " + counts);
        outcomes.stream()
                .filter(outcome -> outcome.status() != SubmissionStatus.ACCEPTED)
                .forEach(outcome -> log.info(() -> String.format("  %-9s %s - %s",
                        outcome.status(), outcome.studentId(), outcome.message())));
    }

    private static void printResults(Logger log, ResultService results, Exam exam) {
        List<Result> ranked = results.resultsForExam(exam.getId());
        log.info(() -> String.format("%nTop 10 results (of %d):", ranked.size()));
        log.info(() -> String.format("  %-5s %-8s %-7s %-6s %s", "Rank", "Student", "Score", "%", "Grade"));
        for (int i = 0; i < Math.min(10, ranked.size()); i++) {
            Result r = ranked.get(i);
            int rank = i + 1;
            log.info(() -> String.format("  %-5d %-8s %5.2f/%-2.0f %6.2f %s", rank, r.studentId(), r.score(),
                    r.totalMarks(), r.percentage(), r.grade()));
        }
        log.info(() -> String.format("Class average: %.2f%%", results.averagePercentage(exam.getId())));
    }

    /** A quiz with a 1-second window: the student submits after it closes and is rejected as LATE. */
    private static void demonstrateDeadline(Logger log, ExamService exams, SubmissionService submissions,
                                            Clock clock, List<Question> questions) throws InterruptedException {
        Instant now = clock.instant();
        exams.createExam(QUIZ, "Short quiz", questions.subList(0, 1), now.minusSeconds(5), now.plusSeconds(1));
        exams.startSession("S001", QUIZ);
        Thread.sleep(1_500);
        SubmissionOutcome late = submissions.submit(
                new Submission("S001", QUIZ, Map.of("Q1", "CompletableFuture"))).join();
        log.info(() -> String.format("%nDeadline check: %s %s - %s", late.status(), late.studentId(),
                late.message()));
    }
}
