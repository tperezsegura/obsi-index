package com.example.obsi.calculation;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

final class TestData {

    static final ConsolidatedBook SAMPLE_CONSOLIDATED_BOOK = new ConsolidatedBook(
            side("100.2/0.8", "100.0/1.2", "99.8/2.3", "99.1/2.0", "99.0/2.0", "98.1/2.0", "98.0/2.0"),
            side("100.3/0.8", "100.4/1.1", "100.6/2.4", "101.1/2.0", "101.2/2.0", "102.0/2.0", "102.1/2.0"));
    static final PriceVolumeCurves SAMPLE_CURVES = new PriceVolumeCurves(SAMPLE_CONSOLIDATED_BOOK);

    private TestData() {
    }

    static Level level(String priceSlashSize) {
        var parts = priceSlashSize.split("/");
        return new Level(new BigDecimal(parts[0]), new BigDecimal(parts[1]));
    }

    static List<Level> side(String... priceSlashSize) {
        return Arrays.stream(priceSlashSize).map(TestData::level).toList();
    }

    static String json(String singleQuoted) {
        return singleQuoted.replace('\'', '"');
    }

    static PriceVolumeCurves curves(List<Level> bids, List<Level> asks) {
        return new PriceVolumeCurves(new ConsolidatedBook(bids, asks));
    }
}
