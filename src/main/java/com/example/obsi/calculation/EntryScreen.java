package com.example.obsi.calculation;

import java.util.ArrayList;
import java.util.List;

import tools.jackson.databind.JsonNode;

final class EntryScreen {

    private EntryScreen() {
    }

    static List<Level> screenSide(JsonNode side) {
        if (!side.isArray()) {
            throw new IllegalArgumentException("side must be a JSON array");
        }
        var levels = new ArrayList<Level>();
        for (JsonNode entry : side) {
            if (entry.isArray() && entry.size() == 2
                    && isPositiveNumber(entry.get(0)) && isPositiveNumber(entry.get(1))) {
                levels.add(new Level(entry.get(0).decimalValue(), entry.get(1).decimalValue()));
            }
        }
        return List.copyOf(levels);
    }

    private static boolean isPositiveNumber(JsonNode node) {
        return node.isNumber() && node.decimalValue().signum() > 0;
    }
}
