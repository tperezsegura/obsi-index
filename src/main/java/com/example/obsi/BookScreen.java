package com.example.obsi;

import tools.jackson.databind.JsonNode;

final class BookScreen {

    sealed interface Result permits Accepted, Excluded {
    }

    record Accepted(Book book) implements Result {
    }

    record Excluded(String label) implements Result {
    }

    private BookScreen() {
    }

    static Result screen(JsonNode book, int index) {
        if (!book.isObject()) {
            return new Excluded(indexLabel(index));
        }
        var name = book.get("exchange");
        if (name == null || !name.isString()) {
            return new Excluded(indexLabel(index));
        }
        var exchange = name.stringValue().strip();
        if (exchange.isEmpty()) {
            return new Excluded(indexLabel(index));
        }
        var bids = book.get("bids");
        var asks = book.get("asks");
        if (bids == null || !bids.isArray() || asks == null || !asks.isArray()) {
            return new Excluded(exchange);
        }
        var screened = new Book(exchange, EntryScreen.screenSide(bids), EntryScreen.screenSide(asks));
        if (screened.bids().isEmpty() || screened.asks().isEmpty()
                || screened.bestBid().compareTo(screened.bestAsk()) >= 0) {
            return new Excluded(exchange);
        }
        return new Accepted(screened);
    }

    private static String indexLabel(int index) {
        return "books[" + index + "]";
    }
}
