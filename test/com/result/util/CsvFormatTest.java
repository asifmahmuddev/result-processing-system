package com.result.util;

import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;

public class CsvFormatTest {

    @Test
    public void plainValuesAreJoinedWithCommasAndEndWithALineFeed() {
        assertEquals("a,b,c\n", CsvFormat.formatLine(Arrays.asList("a", "b", "c")));
    }

    @Test
    public void valuesWithCommasQuotesOrLineBreaksAreQuoted() {
        assertEquals("\"a,b\",\"say \"\"hi\"\"\",\"two\nlines\"\n", CsvFormat.formatLine(Arrays.asList("a,b", "say \"hi\"", "two\nlines")));
    }

    @Test
    public void emptyValuesStayEmpty() {
        assertEquals(",,\n", CsvFormat.formatLine(Arrays.asList("", "", "")));
    }
}
