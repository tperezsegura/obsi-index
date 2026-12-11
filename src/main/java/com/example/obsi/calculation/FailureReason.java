package com.example.obsi.calculation;

public enum FailureReason {
    MALFORMED_INPUT("malformed input"),
    INVALID_CALCULATION_TIME("calculationTime is not an ISO-8601 UTC instant ending in Z"),
    DUPLICATE_EXCHANGE("duplicate exchange name"),
    NO_BOOK_SURVIVES("no constituent book survives screening"),
    UNCROSSING_EXHAUSTED("uncrossing exhausted one side of the book"),
    NO_UTILIZED_DEPTH("no utilized depth: the mid-spread curve never crosses the cutoff");

    private final String message;

    FailureReason(String message) {
        this.message = message;
    }

    public String message() {
        return message;
    }
}
