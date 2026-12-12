package com.example.obsi.io;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import com.example.obsi.calculation.DeviationRule;
import com.example.obsi.calculation.FailureReason;
import com.example.obsi.calculation.ObsiException;
import tools.jackson.databind.JsonNode;

final class NewPedFieldsParser {

    private static final String UNLOCK_START_TIMES_FIELD = "unlockStartTimes";
    private static final String APPROVED_PREMIUMS_FIELD = "approvedPremiums";

    private NewPedFieldsParser() {
    }

    static DeviationRule.NewPed parse(JsonNode input, Instant calculationTime) {
        return new DeviationRule.NewPed(calculationTime, unlockStartTimes(input), approvedPremiums(input));
    }

    private static List<Instant> unlockStartTimes(JsonNode input) {
        var field = input.path(UNLOCK_START_TIMES_FIELD);
        if (field.isMissingNode()) {
            return List.of();
        }
        if (!field.isArray()) {
            throw invalid(UNLOCK_START_TIMES_FIELD + " must be an array");
        }
        return IntStream.range(0, field.size())
                .mapToObj(index -> unlockStartTime(field.get(index), index))
                .toList();
    }

    private static Instant unlockStartTime(JsonNode element, int index) {
        var detail = UNLOCK_START_TIMES_FIELD + "[" + index + "] is not an ISO-8601 UTC instant ending in Z";
        if (!element.isString()) {
            throw invalid(detail);
        }
        try {
            return UtcInstants.parse(element.stringValue());
        } catch (DateTimeParseException e) {
            throw new ObsiException(FailureReason.INVALID_NEW_PED_INPUT, detail, e);
        }
    }

    private static Map<String, BigDecimal> approvedPremiums(JsonNode input) {
        var field = input.path(APPROVED_PREMIUMS_FIELD);
        if (field.isMissingNode()) {
            return Map.of();
        }
        if (!field.isObject()) {
            throw invalid(APPROVED_PREMIUMS_FIELD + " must be an object");
        }
        var premiums = new LinkedHashMap<String, BigDecimal>();
        for (var entry : field.properties()) {
            var exchange = premiumKey(entry.getKey());
            var premium = premiumValue(exchange, entry.getValue());
            if (premiums.putIfAbsent(exchange, premium) != null) {
                throw invalid(APPROVED_PREMIUMS_FIELD + " has two keys that strip to " + exchange);
            }
        }
        return premiums;
    }

    private static String premiumKey(String key) {
        var exchange = key.strip();
        if (exchange.isEmpty()) {
            throw invalid(APPROVED_PREMIUMS_FIELD + " has a key that is blank after stripping");
        }
        return exchange;
    }

    private static BigDecimal premiumValue(String exchange, JsonNode value) {
        if (!value.isNumber()) {
            throw invalid(APPROVED_PREMIUMS_FIELD + "." + exchange + " must be a number");
        }
        return value.decimalValue();
    }

    private static ObsiException invalid(String detail) {
        return new ObsiException(FailureReason.INVALID_NEW_PED_INPUT, detail);
    }
}
