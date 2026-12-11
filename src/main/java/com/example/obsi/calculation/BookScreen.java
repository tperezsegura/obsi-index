package com.example.obsi.calculation;

import java.util.Optional;

import tools.jackson.databind.JsonNode;

final class BookScreen {

    sealed interface Result permits Accepted, Excluded {
    }

    record Accepted(Book book) implements Result {
    }

    record Excluded(int index, Optional<String> exchange) implements Result {

        String label() {
            return exchange.orElse("books[" + index + "]");
        }
    }

    private BookScreen() {
    }

    static Result screen(JsonNode book, int index) {
        if (!book.isObject()) {
            return unnamed(index);
        }
        var name = book.get("exchange");
        if (name == null || !name.isString()) {
            return unnamed(index);
        }
        var exchange = name.stringValue().strip();
        if (exchange.isEmpty()) {
            return unnamed(index);
        }
        var bids = book.get("bids");
        var asks = book.get("asks");
        if (bids == null || !bids.isArray() || asks == null || !asks.isArray()) {
            return named(index, exchange);
        }
        var screened = new Book(exchange, EntryScreen.screenSide(bids), EntryScreen.screenSide(asks));
        if (screened.bids().isEmpty() || screened.asks().isEmpty()
                || screened.bestBid().compareTo(screened.bestAsk()) >= 0) {
            return named(index, exchange);
        }
        return new Accepted(screened);
    }

    private static Excluded unnamed(int index) {
        return new Excluded(index, Optional.empty());
    }

    private static Excluded named(int index, String exchange) {
        return new Excluded(index, Optional.of(exchange));
    }
}
