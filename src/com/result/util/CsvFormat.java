package com.result.util;

import com.result.config.StorageConfig;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Formats CSV lines as described in RFC 4180.
 */
public final class CsvFormat {

    private static final String SEPARATOR = ",";
    private static final String QUOTE = "\"";
    private static final String ESCAPED_QUOTE = QUOTE + QUOTE;

    private CsvFormat() {}

    public static String formatLine(List<String> values) {
        return values.stream().map(CsvFormat::quoteIfNeeded).collect(Collectors.joining(SEPARATOR)) + StorageConfig.LINE_SEPARATOR;
    }

    private static String quoteIfNeeded(String value) {
        boolean needsQuotes = value.contains(SEPARATOR) || value.contains(QUOTE) || value.contains("\r") || value.contains("\n");
        return needsQuotes ? QUOTE + value.replace(QUOTE, ESCAPED_QUOTE) + QUOTE : value;
    }
}
