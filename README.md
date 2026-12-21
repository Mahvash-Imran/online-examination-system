# AI-Based Online Examination System (SE423 Lab Final)

Small-scale online examination system in Java 17 + Maven. Students attempt exams at the same time; the
system manages exam sessions and deadlines, processes submissions concurrently, prevents duplicate
submissions, evaluates answers asynchronously (simulated AI evaluator) and generates results.

## Modules (package `com.giki.exam`)
| Module | Package | Main classes |
|---|---|---|
| Student management | `student` | `Student`, `StudentService` |
| Examination management | `exam` | `Question`, `Exam`, `ExamSession`, `ExamService` |
| Submission processing | `submission`, `pipeline` | `SubmissionService`, `DuplicateSubmissionGuard`, `SubmissionPipeline` |
| Answer evaluation | `evaluation` | `AnswerEvaluator`, `AiAnswerEvaluator` |
| Result generation | `result` | `GradeCalculator`, `Grade`, `Result`, `ResultService` |

## Concurrency
- **Producer-Consumer:** students put answer sheets into a bounded `LinkedBlockingQueue`; a fixed pool of consumer threads takes them.
- **ExecutorService / thread pools:** producers, consumers and evaluators run on fixed thread pools.
- **CompletableFuture:** `supplyAsync` (evaluate) -> `thenApply` (record result) -> `thenApply` (outcome) -> `exceptionally` (rollback).
- **ReentrantLock:** `DuplicateSubmissionGuard` does check-and-register in one locked block, so only one submission per student per exam is accepted.
- **Semaphore:** limits how many AI evaluations run at once.

## Build and run
```
mvn clean compile        # compile
mvn test                 # run JUnit 5 tests
mvn package              # compile + test + build target/online-examination-system-1.0-SNAPSHOT.jar
java -jar target/online-examination-system-1.0-SNAPSHOT.jar
```

## CI/CD
`.github/workflows/maven-ci.yml` builds, tests, packages and runs the demo on every push and on pull requests to `main`.
