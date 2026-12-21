package com.giki.exam.exam;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.giki.exam.support.TestFixture;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ExamServiceTest {
    private TestFixture fx;

    @BeforeEach
    void setUp() {
        fx = new TestFixture();
    }

    @AfterEach
    void tearDown() throws InterruptedException {
        fx.shutdown();
    }

    @Test
    void totalMarksIsSumOfQuestionMarks() {
        assertEquals(20.0, fx.exam.totalMarks(), 0.001);
    }

    @Test
    void registeredStudentCanStartSessionWhileExamIsOpen() {
        fx.enrol("S001");
        assertTrue(fx.exams.hasSession("S001", TestFixture.EXAM_ID));
    }

    @Test
    void sessionCannotStartAfterDeadline() {
        fx.students.register("S001", "Ali");
        fx.clock.setInstant(TestFixture.DEADLINE.plusSeconds(1));
        assertThrows(IllegalStateException.class, () -> fx.exams.startSession("S001", TestFixture.EXAM_ID));
    }

    @Test
    void sessionCannotStartForUnknownStudent() {
        assertThrows(IllegalArgumentException.class, () -> fx.exams.startSession("S404", TestFixture.EXAM_ID));
    }

    @Test
    void duplicateExamIdIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> fx.exams.createExam(TestFixture.EXAM_ID, "Copy",
                fx.exam.getQuestions(), TestFixture.T0, TestFixture.DEADLINE));
    }

    @Test
    void deadlineMustBeAfterStart() {
        List<Question> questions = fx.exam.getQuestions();
        assertThrows(IllegalArgumentException.class, () -> new Exam("EX2", "Bad", questions,
                TestFixture.DEADLINE, TestFixture.T0));
    }
}
