package com.result.config;

public final class DisplayConfig {

    public static final String APPLICATION_NAME = "Result Processing System";
    public static final String VERSION = "1.2";
    public static final String DESCRIPTION = "Record course marks, calculate grades and CGPA, and review student results.";
    public static final String LICENSE_NOTICE = "Licensed under the Apache License 2.0.";
    public static final String WINDOW_TITLE_FORMAT = "%s - %s";
    public static final String STYLESHEET = "/com/result/ui/app.css";

    // An em dash, shown where a value does not apply.
    public static final String NOT_APPLICABLE = "\u2014";
    // Day-month-year, such as 05-03-1980. The year is uuuu, not yyyy, because strict parsing needs it.
    public static final String DATE_PATTERN = "dd-MM-uuuu";
    public static final String DATE_PROMPT = "dd-MM-yyyy";

    public static final double MAIN_WINDOW_MINIMUM_WIDTH = 1024;
    public static final double MAIN_WINDOW_MINIMUM_HEIGHT = 680;
    public static final double MAIN_WINDOW_WIDTH = 1240;
    public static final double MAIN_WINDOW_HEIGHT = 780;

    private DisplayConfig() {}
}
