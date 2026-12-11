package com.example.obsi.calculation;

import java.util.List;

interface DeviationScreen {

    Result apply(List<Book> books);

    record Result(List<Book> kept, List<Book> excluded) {
    }
}
