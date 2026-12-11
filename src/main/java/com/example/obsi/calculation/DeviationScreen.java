package com.example.obsi.calculation;

import java.util.List;

interface DeviationScreen {

    Result apply(List<Book> books);

    record Result(List<Book> kept, List<Book> excluded) {

        public Result {
            kept = List.copyOf(kept);
            excluded = List.copyOf(excluded);
        }
    }
}
