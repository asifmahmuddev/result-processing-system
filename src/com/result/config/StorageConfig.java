package com.result.config;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * All paths are relative to the folder the application runs from.
 */
public final class StorageConfig {

    private static final Path DATA_DIRECTORY = Paths.get("data");

    public static final Path DATABASE_FILE = DATA_DIRECTORY.resolve("results.db");
    public static final Path EXPORTS_DIRECTORY = DATA_DIRECTORY.resolve("exports");

    public static final Charset EXPORT_CHARSET = StandardCharsets.UTF_8;
    // Used for all generated multi-line text, including files written on Windows.
    public static final String LINE_SEPARATOR = "\n";
    // Course code, section, term, and year of the exported course.
    public static final String EXPORT_FILE_NAME_FORMAT = "%s_section-%d_%s-%d.csv";
    public static final String EXPORT_FILE_DESCRIPTION = "CSV files (*.csv)";
    public static final String EXPORT_FILE_PATTERN = "*.csv";

    private StorageConfig() {}
}
