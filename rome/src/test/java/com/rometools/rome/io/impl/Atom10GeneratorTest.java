package com.rometools.rome.io.impl;

import static org.junit.Assert.assertEquals;

import java.util.Collections;

import org.junit.Test;

import com.rometools.rome.feed.atom.Content;
import com.rometools.rome.feed.atom.Entry;
import com.rometools.rome.feed.atom.Feed;
import com.rometools.rome.io.WireFeedOutput;

public class Atom10GeneratorTest {

    @Test
    public void testGenerateContentXmlBase() throws Exception {

        final Content content = new Content();
        content.setType("html");
        content.setValue("text");
        content.setXmlBase("https://example.com/");

        final Entry entry = new Entry();
        entry.setContents(Collections.singletonList(content));

        final Feed feed = new Feed("atom_1.0");
        feed.setEntries(Collections.singletonList(entry));

        // @formatter:off
        final String expected =
            "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\r\n" +
            "<feed xmlns=\"http://www.w3.org/2005/Atom\">\r\n" +
            "  <entry>\r\n" +
            "    <content type=\"html\" xml:base=\"https://example.com/\">text</content>\r\n" +
            "  </entry>\r\n" +
            "</feed>\r\n";
        // @formatter:on

        assertEquals(expected, new WireFeedOutput().outputString(feed));

    }

}
