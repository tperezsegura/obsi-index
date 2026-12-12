package com.example.obsi.calculation;

public enum FailureReason {
    INVALID_ARGUMENTS("invalid arguments", true),
    UNREADABLE_INPUT("cannot read input file", true),
    MALFORMED_INPUT("malformed input", true),
    INVALID_CALCULATION_TIME("calculationTime is not an ISO-8601 UTC instant ending in Z", true),
    DUPLICATE_EXCHANGE("duplicate exchange name", true),
    INVALID_NEW_PED_INPUT("invalid --new-ped input", true),
    NO_BOOK_SURVIVES("no constituent book survives screening", false),
    UNCROSSING_EXHAUSTED("uncrossing exhausted one side of the book", false),
    NO_UTILIZED_DEPTH("no utilized depth: the mid-spread curve never crosses the cutoff", false);

    private final String message;
    private final boolean inputError;

    FailureReason(String message, boolean inputError) {
        this.message = message;
        this.inputError = inputError;
    }

    String message() {
        return message;
    }

    public boolean isInputError() {
        return inputError;
    }
}
