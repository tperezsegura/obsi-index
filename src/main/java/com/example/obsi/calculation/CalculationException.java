package com.example.obsi.calculation;

import java.util.Objects;
import java.util.Optional;

public final class CalculationException extends RuntimeException {

    private final FailureReason reason;
    private final String detail;

    public CalculationException(FailureReason reason) {
        this(reason, null);
    }

    public CalculationException(FailureReason reason, String detail) {
        super(detail == null ? reason.message() : reason.message() + ": " + detail);
        this.reason = Objects.requireNonNull(reason);
        this.detail = detail;
    }

    public FailureReason reason() {
        return reason;
    }

    public Optional<String> detail() {
        return Optional.ofNullable(detail);
    }
}
