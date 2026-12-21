package com.giki.exam.result;

public class GradeCalculator {

    public Grade gradeFor(double percentage) {
        if (percentage < 0 || percentage > 100) {
            throw new IllegalArgumentException("Percentage must be between 0 and 100.");
        }
        if (percentage >= 85) {
            return Grade.A;
        } else if (percentage >= 70) {
            return Grade.B;
        } else if (percentage >= 55) {
            return Grade.C;
        } else if (percentage >= 40) {
            return Grade.D;
        } else {
            return Grade.F;
        }
    }
}
