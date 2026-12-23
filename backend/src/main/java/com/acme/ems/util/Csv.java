package com.acme.ems.util;

import java.util.Arrays;
import java.util.stream.Collectors;

/** Writes rows that spreadsheet programs open correctly. */
public final class Csv {

    /** Tells Excel that the file is UTF-8; without it, accented names are garbled. */
    public static final String UTF8_MARK = "\uFEFF";

    private Csv() {
    }

    /** A null value becomes an empty cell. */
    public static String row(Object... values) {
        return Arrays.stream(values).map(Csv::cell).collect(Collectors.joining(",", "", "\r\n"));
    }

    private static String cell(Object value) {
        String text = value == null ? "" : value.toString();
        if (value instanceof String && startsFormula(text)) {
            text = "'" + text;
        }
        boolean needsQuotes = text.chars().anyMatch(c -> c == ',' || c == '"' || c == '\n' || c == '\r');
        return needsQuotes ? '"' + text.replace("\"", "\"\"") + '"' : text;
    }

    /** A spreadsheet would run such text as a formula, so a typed name could act on the reader's computer. */
    private static boolean startsFormula(String text) {
        return !text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0;
    }
}
