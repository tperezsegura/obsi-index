package com.example.obsi.io;

import java.time.Instant;
import java.time.format.DateTimeParseException;

import com.example.obsi.calculation.BooksInput;
import com.example.obsi.calculation.DeviationRule;
import com.example.obsi.calculation.FailureReason;
import com.example.obsi.calculation.ObsiException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;

public final class InputParser {

    private static final String CALCULATION_TIME_FIELD = "calculationTime";
    static final String BOOKS_FIELD = "books";

    private InputParser() {
    }

    public static ParsedInput parse(String json, DeviationMode mode) {
        var input = requireObject(readTree(json));
        var duplicates = DuplicateKeyScan.scan(json);
        var calculationTime = requireString(input, CALCULATION_TIME_FIELD);
        var books = requireArray(input, BOOKS_FIELD);
        var time = requireUtcInstant(calculationTime);
        DeviationRule deviationRule = switch (mode) {
            case BASELINE -> new DeviationRule.Baseline();
            case NEW_PED -> NewPedFieldsParser.parse(input, time);
        };
        return new ParsedInput(calculationTime, new BooksInput(books, duplicates), deviationRule);
    }

    private static JsonNode readTree(String json) {
        try {
            return Json.MAPPER.readTree(json);
        } catch (JacksonException e) {
            throw new ObsiException(FailureReason.MALFORMED_INPUT, "input is not valid JSON", e);
        }
    }

    private static JsonNode requireObject(JsonNode input) {
        if (!input.isObject()) {
            throw malformed("input must be a JSON object");
        }
        return input;
    }

    private static String requireString(JsonNode input, String field) {
        var value = requirePresent(input, field);
        if (!value.isString()) {
            throw malformed(field + " must be a string");
        }
        return value.stringValue();
    }

    private static JsonNode requireArray(JsonNode input, String field) {
        var value = requirePresent(input, field);
        if (!value.isArray()) {
            throw malformed(field + " must be an array");
        }
        return value;
    }

    private static JsonNode requirePresent(JsonNode input, String field) {
        var value = input.path(field);
        if (value.isMissingNode()) {
            throw malformed(field + " is missing");
        }
        return value;
    }

    private static ObsiException malformed(String detail) {
        return new ObsiException(FailureReason.MALFORMED_INPUT, detail);
    }

    private static Instant requireUtcInstant(String calculationTime) {
        try {
            return UtcInstants.parse(calculationTime);
        } catch (DateTimeParseException e) {
            throw new ObsiException(FailureReason.INVALID_CALCULATION_TIME, calculationTime, e);
        }
    }
}
