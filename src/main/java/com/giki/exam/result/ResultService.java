package com.giki.exam.result;

import com.giki.exam.exam.Exam;
import com.giki.exam.exam.ExamSession;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Result generation module. Thread-safe store of one result per student per exam. */
public class ResultService {
    private final Map<String, Result> results = new ConcurrentHashMap<>();
    private final GradeCalculator gradeCalculator;

    public ResultService(GradeCalculator gradeCalculator) {
        this.gradeCalculator = gradeCalculator;
    }

    public Result recordResult(String studentId, Exam exam, double score) {
        double total = exam.totalMarks();
        if (score < 0 || score > total) {
            throw new IllegalArgumentException("Score must be between 0 and " + total);
        }
        double percentage = Math.round(score * 10_000 / total) / 100.0;
        Result result = new Result(studentId, exam.getId(), score, total, percentage,
                gradeCalculator.gradeFor(percentage));
        if (results.putIfAbsent(ExamSession.key(studentId, exam.getId()), result) != null) {
            throw new IllegalStateException("Result already exists for " + studentId);
        }
        return result;
    }

    public Optional<Result> findResult(String studentId, String examId) {
        return Optional.ofNullable(results.get(ExamSession.key(studentId, examId)));
    }

    /** Results for one exam, highest score first (ties by student ID). */
    public List<Result> resultsForExam(String examId) {
        return results.values().stream()
                .filter(result -> result.examId().equals(examId))
                .sorted(Comparator.comparingDouble(Result::score).reversed()
                        .thenComparing(Result::studentId))
                .toList();
    }

    public double averagePercentage(String examId) {
        return resultsForExam(examId).stream().mapToDouble(Result::percentage).average().orElse(0);
    }
}
