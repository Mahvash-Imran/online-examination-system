package com.giki.exam.submission;

import com.giki.exam.exam.ExamSession;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Prevents duplicate submissions. The check and the update happen inside ONE locked block,
 * so two threads can never both see "not submitted yet" (no check-then-act race).
 */
public class DuplicateSubmissionGuard {
    private final ReentrantLock lock = new ReentrantLock();
    private final Set<String> submitted = new HashSet<>();

    /** @return true for the first submission of this student for this exam, false for any repeat. */
    public boolean tryRegister(String studentId, String examId) {
        lock.lock();
        try {
            return submitted.add(ExamSession.key(studentId, examId));
        } finally {
            lock.unlock();
        }
    }

    /** Rollback used when evaluation fails, so the student can submit again. */
    public void release(String studentId, String examId) {
        lock.lock();
        try {
            submitted.remove(ExamSession.key(studentId, examId));
        } finally {
            lock.unlock();
        }
    }

    public int submittedCount() {
        lock.lock();
        try {
            return submitted.size();
        } finally {
            lock.unlock();
        }
    }
}
