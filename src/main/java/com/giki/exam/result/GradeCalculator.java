package com.giki.exam.result;

/** Converts a percentage into a grade. Built with Red-Green-Refactor (see GradeCalculatorTest). */
public class GradeCalculator {
    private static final double MIN_PERCENTAGE = 0;
    private static final double MAX_PERCENTAGE = 100;

    public Grade gradeFor(double percentage) {
        if (Double.isNaN(percentage) || percentage < MIN_PERCENTAGE || percentage > MAX_PERCENTAGE) {
            throw new IllegalArgumentException("Percentage must be between 0 and 100.");
        }
        for (Grade grade : Grade.values()) {
            if (percentage >= grade.minimumPercentage()) {
                return grade;
            }
        }
        return Grade.F;
    }
}
