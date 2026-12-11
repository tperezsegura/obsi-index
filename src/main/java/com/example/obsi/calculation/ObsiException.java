package com.example.obsi.calculation;

import java.util.Objects;
import java.util.Optional;

public final class ObsiException extends RuntimeException {

    private final FailureReason reason;
    private final String detail;

    public ObsiException(FailureReason reason) {
        this(reason, null, null);
    }

    public ObsiException(FailureReason reason, String detail) {
        this(reason, detail, null);
    }

    public ObsiException(FailureReason reason, String detail, Throwable cause) {
        super(message(reason, detail), cause);
        this.reason = reason;
        this.detail = detail;
    }

    private static String message(FailureReason reason, String detail) {
        Objects.requireNonNull(reason);
        return detail == null ? reason.message() : reason.message() + ": " + detail;
    }

    public FailureReason reason() {
        return reason;
    }

    public Optional<String> detail() {
        return Optional.ofNullable(detail);
    }
}
