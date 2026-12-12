package com.example.obsi.io;

import java.time.Instant;
import java.time.format.DateTimeParseException;

final class UtcInstants {

    private static final String UTC_DESIGNATOR = "Z";

    private UtcInstants() {
    }

    static Instant parse(String text) {
        if (!text.endsWith(UTC_DESIGNATOR)) {
            throw new DateTimeParseException("a UTC instant must end in " + UTC_DESIGNATOR, text, text.length());
        }
        return Instant.parse(text);
    }
}
