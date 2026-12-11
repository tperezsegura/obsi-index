package com.example.obsi.calculation;

import java.util.Locale;
import java.util.Optional;

import tools.jackson.databind.JsonNode;

final class BookScreen {

    private static final String EXCHANGE_FIELD = "exchange";
    private static final String BIDS_FIELD = "bids";
    private static final String ASKS_FIELD = "asks";
    private static final String INDEX_LABEL_FORMAT = "books[%d]";

    sealed interface Result permits Accepted, Excluded {
    }

    record Accepted(Book book) implements Result {
    }

    record Excluded(int index, Optional<String> exchange) implements Result {

        String label() {
            return exchange.orElse(String.format(Locale.ROOT, INDEX_LABEL_FORMAT, index));
        }
    }

    private BookScreen() {
    }

    static Result screen(JsonNode book, int index) {
        var exchangeName = exchangeName(book);
        if (exchangeName.isEmpty()) {
            return unnamed(index);
        }
        var exchange = exchangeName.get();
        if (!hasSideArrays(book)) {
            return named(index, exchange);
        }
        var screened = screenSides(book, exchange);
        if (hasEmptySide(screened) || isCrossedOrLocked(screened)) {
            return named(index, exchange);
        }
        return new Accepted(screened);
    }

    private static Optional<String> exchangeName(JsonNode book) {
        if (!book.isObject()) {
            return Optional.empty();
        }
        var name = book.path(EXCHANGE_FIELD);
        if (!name.isString()) {
            return Optional.empty();
        }
        return Optional.of(name.stringValue().strip()).filter(stripped -> !stripped.isEmpty());
    }

    private static boolean hasSideArrays(JsonNode book) {
        return book.path(BIDS_FIELD).isArray() && book.path(ASKS_FIELD).isArray();
    }

    private static Book screenSides(JsonNode book, String exchange) {
        return new Book(exchange,
                EntryScreen.screenSide(book.path(BIDS_FIELD)),
                EntryScreen.screenSide(book.path(ASKS_FIELD)));
    }

    private static boolean hasEmptySide(Book book) {
        return book.bids().isEmpty() || book.asks().isEmpty();
    }

    private static boolean isCrossedOrLocked(Book book) {
        return book.bestBid().compareTo(book.bestAsk()) >= 0;
    }

    private static Excluded unnamed(int index) {
        return new Excluded(index, Optional.empty());
    }

    private static Excluded named(int index, String exchange) {
        return new Excluded(index, Optional.of(exchange));
    }
}
