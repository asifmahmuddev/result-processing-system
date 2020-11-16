package com.result.config;

import org.junit.Test;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

import static org.junit.Assert.assertEquals;

/**
 * Checks that the name and version shown on screen match the ones the build writes into the jar's manifest.
 */
public class DisplayConfigTest {

    private static final Path BUILD_SETTINGS = Paths.get("nbproject", "project.properties");

    @Test
    public void theNameAndVersionMatchTheBuildSettings() throws Exception {
        Properties buildSettings = new Properties();
        try (Reader reader = Files.newBufferedReader(BUILD_SETTINGS, StandardCharsets.UTF_8)) {
            buildSettings.load(reader);
        }

        assertEquals("application.title in " + BUILD_SETTINGS, readConstant("APPLICATION_NAME"), buildSettings.getProperty("application.title"));
        assertEquals("application.version in " + BUILD_SETTINGS, readConstant("VERSION"), buildSettings.getProperty("application.version"));
    }

    /**
     * Reads a DisplayConfig constant at run time. Naming the constant in code would compile its value into this class, and a build that recompiles only
     * DisplayConfig would leave the old value here.
     */
    private static Object readConstant(String name) throws ReflectiveOperationException {
        return DisplayConfig.class.getField(name).get(null);
    }
}
