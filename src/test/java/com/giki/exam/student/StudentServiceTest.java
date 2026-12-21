package com.giki.exam.student;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StudentServiceTest {
    private final StudentService service = new StudentService();

    @Test
    void registeredStudentCanBeFound() {
        service.register("S001", "Ali Khan");
        assertTrue(service.isRegistered("S001"));
        assertEquals("Ali Khan", service.findStudent("S001").orElseThrow().name());
    }

    @Test
    void duplicateStudentIdIsRejected() {
        service.register("S001", "Ali Khan");
        assertThrows(IllegalArgumentException.class, () -> service.register("S001", "Someone Else"));
    }

    @Test
    void blankNameIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> service.register("S002", " "));
    }

    @Test
    void unknownStudentIsNotRegistered() {
        assertFalse(service.isRegistered("S404"));
        assertFalse(service.isRegistered(null));
    }
}
