package com.example.obsi.calculation;

import java.util.List;

import tools.jackson.databind.JsonNode;

final class EntryScreen {

    private EntryScreen() {
    }

    static List<Level> screenSide(JsonNode side) {
        if (!side.isArray()) {
            throw new IllegalArgumentException("side must be a JSON array");
        }
        return side.valueStream()
                .filter(EntryScreen::isValidEntry)
                .map(EntryScreen::toLevel)
                .toList();
    }

    private static boolean isValidEntry(JsonNode entry) {
        return entry.isArray() && entry.size() == 2
                && isPositiveNumber(entry.get(0)) && isPositiveNumber(entry.get(1));
    }

    private static Level toLevel(JsonNode entry) {
        return new Level(entry.get(0).decimalValue(), entry.get(1).decimalValue());
    }

    private static boolean isPositiveNumber(JsonNode node) {
        return node.isNumber() && node.decimalValue().signum() > 0;
    }
}
