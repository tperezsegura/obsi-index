package com.example.obsi.calculation;

public enum DeviationRule {
    BASELINE(new BaselineDeviationScreen());

    private final DeviationScreen screen;

    DeviationRule(DeviationScreen screen) {
        this.screen = screen;
    }

    DeviationScreen screen() {
        return screen;
    }
}
