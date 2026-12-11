package com.example.obsi.calculation;

import java.util.Map;

import tools.jackson.databind.JsonNode;

public record BooksInput(JsonNode array, Map<Integer, KeyDuplication> duplicates) {

    public BooksInput {
        if (array == null || !array.isArray()) {
            throw new IllegalArgumentException("books must be a JSON array");
        }
        duplicates = Map.copyOf(duplicates);
        duplicates.forEach((index, duplication) -> requireRecordable(array, index, duplication));
    }

    public KeyDuplication duplicationAt(int index) {
        return duplicates.getOrDefault(index, KeyDuplication.NONE);
    }

    private static void requireRecordable(JsonNode array, int index, KeyDuplication duplication) {
        if (index < 0 || index >= array.size()) {
            throw new IllegalArgumentException(
                    "duplicate recorded for book " + index + " of " + array.size() + " books");
        }
        if (duplication == KeyDuplication.NONE) {
            throw new IllegalArgumentException("NONE recorded for book " + index + "; leave it out instead");
        }
    }
}
