package com.giki.exam.student;

/** Immutable student (safe to share between threads). */
public record Student(String id, String name) {
    public Student {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Student ID is required.");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Student name is required.");
        }
        id = id.trim();
        name = name.trim();
    }
}
