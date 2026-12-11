package com.example.obsi.io;

import java.util.Objects;

import com.example.obsi.calculation.ObsiCalculation.CalculationResult;
import tools.jackson.databind.node.ObjectNode;

public final class OutputFormatter {

    private static final String INDEX_FIELD = "index";
    private static final String CALCULATION_TIME_FIELD = "calculationTime";
    private static final String STATUS_FIELD = "status";
    private static final String VALUE_FIELD = "value";
    private static final String METADATA_FIELD = "metadata";
    private static final String UTILIZED_DEPTH_FIELD = "utilizedDepth";
    private static final String EXCLUDED_EXCHANGES_FIELD = "excludedExchanges";
    private static final String REASON_FIELD = "reason";

    private static final String INDEX_NAME = "OBSI";
    private static final String PUBLISHED = "published";
    private static final String FAILED = "failed";

    private OutputFormatter() {
    }

    public static String success(String calculationTime, CalculationResult result) {
        Objects.requireNonNull(calculationTime);
        var output = indexOutput()
                .put(CALCULATION_TIME_FIELD, calculationTime)
                .put(STATUS_FIELD, PUBLISHED)
                .put(VALUE_FIELD, result.value().toPlainString());
        var metadata = output.putObject(METADATA_FIELD)
                .put(UTILIZED_DEPTH_FIELD, result.utilizedDepth().toPlainString());
        var excludedExchanges = metadata.putArray(EXCLUDED_EXCHANGES_FIELD);
        result.excludedExchanges().forEach(excludedExchanges::add);
        return write(output);
    }

    public static String failure(String calculationTime, String reason) {
        Objects.requireNonNull(calculationTime);
        return write(indexOutput()
                .put(CALCULATION_TIME_FIELD, calculationTime)
                .put(STATUS_FIELD, FAILED)
                .put(REASON_FIELD, reason));
    }

    public static String failureWithoutTime(String reason) {
        return write(indexOutput()
                .putNull(CALCULATION_TIME_FIELD)
                .put(STATUS_FIELD, FAILED)
                .put(REASON_FIELD, reason));
    }

    private static ObjectNode indexOutput() {
        return Json.MAPPER.createObjectNode().put(INDEX_FIELD, INDEX_NAME);
    }

    private static String write(ObjectNode output) {
        return Json.MAPPER.writeValueAsString(output);
    }
}
