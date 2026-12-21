package com.giki.exam.student;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Student management module: registration and lookup. Thread-safe. */
public class StudentService {
    private final Map<String, Student> students = new ConcurrentHashMap<>();

    public Student register(String id, String name) {
        Student student = new Student(id, name);
        if (students.putIfAbsent(student.id(), student) != null) {
            throw new IllegalArgumentException("Student already registered: " + student.id());
        }
        return student;
    }

    public Optional<Student> findStudent(String id) {
        return Optional.ofNullable(id == null ? null : students.get(id));
    }

    public boolean isRegistered(String id) {
        return findStudent(id).isPresent();
    }

    public Collection<Student> allStudents() {
        return List.copyOf(students.values());
    }
}
