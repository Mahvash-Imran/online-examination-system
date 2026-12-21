package com.giki.exam.result;

/** Grade bands, highest first. Each grade starts at its minimum percentage. */
public enum Grade {
    A(85),
    B(70),
    C(55),
    D(40),
    F(0);

    private final double minimumPercentage;

    Grade(double minimumPercentage) {
        this.minimumPercentage = minimumPercentage;
    }

    public double minimumPercentage() {
        return minimumPercentage;
    }
}
