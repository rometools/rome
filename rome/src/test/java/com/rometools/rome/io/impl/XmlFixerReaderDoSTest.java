package com.rometools.rome.io.impl;

import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.io.StringReader;

import org.junit.Test;

public class XmlFixerReaderDoSTest {

    private static final long MAX_MILLIS = 500;

    private static final int COUNT = 400_000;

    private static String repeat(final String prefix, final String unit, final int n, final String suffix) {
        final StringBuilder builder = new StringBuilder(prefix.length() + unit.length() * n + suffix.length());
        builder.append(prefix);
        for (int i = 0; i < n; i++) {
            builder.append(unit);
        }
        builder.append(suffix);
        return builder.toString();
    }

    private static long measureReadTime(final String xml) throws IOException {
        try (XmlFixerReader reader = new XmlFixerReader(new StringReader(xml))) {
            final char[] buf = new char[8192];
            final long start = System.currentTimeMillis();
            while (reader.read(buf, 0, buf.length) != -1) {
                // just consume
            }
            final long end = System.currentTimeMillis();
            return end - start;
        }
    }

    private static void assertFast(final String description, final String xml) throws IOException {
        final long millis = measureReadTime(xml);
        assertTrue(description + " took " + millis + " ms (limit " + MAX_MILLIS + " ms)", millis < MAX_MILLIS);
    }

    @Test
    public void runOfOpeningBracketsAfterLessThan() throws IOException {
        assertFast("'<' followed by " + COUNT + " x '['", repeat("<a>x<", "[", COUNT, "</a>"));
    }

    @Test
    public void bracketsSeparatedByOtherCharacters() throws IOException {
        assertFast("'<' followed by " + COUNT + " x 'x['", repeat("<a>x<", "x[", COUNT, "</a>"));
    }

    @Test
    public void manyOtherCharactersAfterLessThanAreLinear() throws IOException {
        assertFast("'<' followed by " + COUNT + " x 'x'", repeat("<a>x<", "x", COUNT, "</a>"));
    }

}
