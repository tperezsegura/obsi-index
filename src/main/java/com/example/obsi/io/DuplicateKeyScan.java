package com.example.obsi.io;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.function.Consumer;

import com.example.obsi.calculation.FailureReason;
import com.example.obsi.calculation.KeyDuplication;
import com.example.obsi.calculation.ObsiException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;

final class DuplicateKeyScan {

    private static final String EXCHANGE_FIELD = "exchange";

    private final JsonParser parser;
    private final Map<Integer, KeyDuplication> duplicates = new HashMap<>();

    private DuplicateKeyScan(JsonParser parser) {
        this.parser = parser;
    }

    static Map<Integer, KeyDuplication> scan(String json) {
        try (var parser = Json.MAPPER.createParser(json)) {
            return new DuplicateKeyScan(parser).scanInput();
        }
    }

    private Map<Integer, KeyDuplication> scanInput() {
        if (parser.nextToken() != JsonToken.START_OBJECT) {
            throw new IllegalArgumentException("duplicate key scan needs a JSON object");
        }
        scanTopLevelObject();
        return Map.copyOf(duplicates);
    }

    private void scanTopLevelObject() {
        var keys = new HashSet<String>();
        while (parser.nextToken() == JsonToken.PROPERTY_NAME) {
            var key = parser.currentName();
            if (!keys.add(key)) {
                failRun(key);
            }
            var valueStart = parser.nextToken();
            if (key.equals(InputParser.BOOKS_FIELD) && valueStart == JsonToken.START_ARRAY) {
                scanBooks();
            } else {
                scanValue(DuplicateKeyScan::failRun);
            }
        }
    }

    private void scanBooks() {
        for (int index = 0; parser.nextToken() != JsonToken.END_ARRAY; index++) {
            scanBook(index);
        }
    }

    private void scanBook(int index) {
        Consumer<String> insideBook = _ -> markBook(index, KeyDuplication.INSIDE_BOOK);
        if (parser.currentToken() == JsonToken.START_OBJECT) {
            scanObject(key -> markBook(index, ownKeyDuplication(key)), insideBook);
        } else {
            scanValue(insideBook);
        }
    }

    private void scanObject(Consumer<String> onDuplicateHere, Consumer<String> onDuplicateNested) {
        var keys = new HashSet<String>();
        while (parser.nextToken() == JsonToken.PROPERTY_NAME) {
            var key = parser.currentName();
            if (!keys.add(key)) {
                onDuplicateHere.accept(key);
            }
            parser.nextToken();
            scanValue(onDuplicateNested);
        }
    }

    private void scanValue(Consumer<String> onDuplicate) {
        switch (parser.currentToken()) {
            case START_OBJECT -> scanObject(onDuplicate, onDuplicate);
            case START_ARRAY -> {
                while (parser.nextToken() != JsonToken.END_ARRAY) {
                    scanValue(onDuplicate);
                }
            }
            default -> {
            }
        }
    }

    private static KeyDuplication ownKeyDuplication(String key) {
        return key.equals(EXCHANGE_FIELD) ? KeyDuplication.EXCHANGE_KEY : KeyDuplication.INSIDE_BOOK;
    }

    private void markBook(int index, KeyDuplication duplication) {
        if (duplication == KeyDuplication.EXCHANGE_KEY) {
            duplicates.put(index, duplication);
        } else {
            duplicates.putIfAbsent(index, duplication);
        }
    }

    private static void failRun(String key) {
        throw new ObsiException(FailureReason.MALFORMED_INPUT, "duplicate key: " + key);
    }
}
