package com.example.obsi.io;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.util.List;

import com.example.obsi.calculation.ObsiCalculation.CalculationResult;
import org.junit.jupiter.api.Test;

class OutputFormatterTest {

    @Test
    void successLine() {
        var result = new CalculationResult(new BigDecimal("100.23"), new BigDecimal("4"), List.of("Gamma", "Delta"));
        assertEquals("""
                {"index":"OBSI","calculationTime":"2026-10-27T12:00:00Z","status":"published",\
                "value":"100.23","metadata":{"utilizedDepth":"4","excludedExchanges":["Gamma","Delta"]}}""",
                OutputFormatter.success("2026-10-27T12:00:00Z", result));
    }

    @Test
    void valueKeepsTrailingZeros() {
        var result = new CalculationResult(new BigDecimal("100.00"), new BigDecimal("2"), List.of());
        assertEquals("""
                {"index":"OBSI","calculationTime":"2026-10-27T12:00:00Z","status":"published",\
                "value":"100.00","metadata":{"utilizedDepth":"2","excludedExchanges":[]}}""",
                OutputFormatter.success("2026-10-27T12:00:00Z", result));
    }

    @Test
    void utilizedDepthIsWrittenWithoutExponent() {
        var result = new CalculationResult(new BigDecimal("100.23"), new BigDecimal("1E+1"), List.of());
        assertEquals("""
                {"index":"OBSI","calculationTime":"2026-10-27T12:00:00Z","status":"published",\
                "value":"100.23","metadata":{"utilizedDepth":"10","excludedExchanges":[]}}""",
                OutputFormatter.success("2026-10-27T12:00:00Z", result));
    }

    @Test
    void failureLineWithTime() {
        assertEquals("""
                {"index":"OBSI","calculationTime":"2026-10-27T12:00:00Z","status":"failed",\
                "reason":"no constituent book survives screening"}""",
                OutputFormatter.failure("2026-10-27T12:00:00Z", "no constituent book survives screening"));
    }

    @Test
    void failureLineWithoutTime() {
        assertEquals("""
                {"index":"OBSI","calculationTime":null,"status":"failed",\
                "reason":"malformed input: input is not valid JSON"}""",
                OutputFormatter.failureWithoutTime("malformed input: input is not valid JSON"));
    }
}
