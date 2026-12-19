package com.rometools.rome.io.impl;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.io.SyndFeedInput;

import java.io.StringReader;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

import org.junit.Test;

public class DateParserTest {

    @Test
    public void parseW3CDateTimeIsOk() throws Exception {
        assertEquals(
                new Date(1000),
                DateParser.parseW3CDateTime("1970-01-01T00:00:01+00:00", Locale.US)
        );
    }

    @Test
    public void parseW3CDateTimeWithTrailingWhitespaceIsOk() throws Exception {
        assertEquals(
                new Date(1000),
                DateParser.parseW3CDateTime("1970-01-01T00:00:01+00:00   ", Locale.US)
        );
    }
    
    @Test
    public void parseRFC822DateTimeWithTimeZoneIsOk() throws Exception {
    	// Sat, 28 Mar 2020 13:42:38 IST
    	Calendar c = Calendar.getInstance();
    	c.set(2020, 2, 28, 13, 42, 38);
    	c.clear(Calendar.MILLISECOND);
    	c.setTimeZone(TimeZone.getTimeZone("IST"));
    	
    	assertEquals(
                c.getTime(),
                DateParser.parseRFC822("Sat, 28 Mar 20 09:12:38 CET", Locale.US)
        );
    }

    @Test
    public void parseRFC822DateTimeWithLocalizedNamesIsOk() throws Exception {
        assertEquals(
                new Date(1000),
                DateParser.parseRFC822("gio, 01 gen 1970 00:00:01 GMT", Locale.ITALIAN)
        );
    }

    @Test
    public void parseRFC822DateTimeWithEnglishNamesAndOtherLocaleIsOk() throws Exception {
        assertEquals(
                new Date(1000),
                DateParser.parseRFC822("Thu, 01 Jan 1970 00:00:01 GMT", Locale.ITALIAN)
        );
    }

    @Test
    public void parseRFC822DateTimeWithLocalizedNamesAndUsLocaleIsNull() throws Exception {
        assertNull(DateParser.parseRFC822("gio, 01 gen 1970 00:00:01 GMT", Locale.US));
    }

    @Test
    public void parseFeedWithEnglishAndLocalizedDatesIsOk() throws Exception {
        // @formatter:off
        final String xml =
            "<rss version=\"2.0\">" +
            "  <channel>" +
            "    <lastBuildDate>Thu, 01 Jan 1970 00:00:01 GMT</lastBuildDate>" +
            "    <item>" +
            "      <pubDate>gio, 01 gen 1970 00:00:02 GMT</pubDate>" +
            "    </item>" +
            "  </channel>" +
            "</rss>";
        // @formatter:on

        final SyndFeed feed = new SyndFeedInput(false, Locale.ITALIAN).build(new StringReader(xml));

        assertEquals(new Date(1000), feed.getPublishedDate());
        assertEquals(new Date(2000), feed.getEntries().get(0).getPublishedDate());
    }
}
