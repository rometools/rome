package com.rometools.rome.io.impl;

import static java.lang.String.join;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.util.Locale;

import org.jdom2.JDOMException;
import org.jdom2.input.JDOMParseException;
import org.junit.Test;

import com.rometools.rome.feed.atom.Entry;
import com.rometools.rome.feed.atom.Feed;
import com.rometools.rome.io.FeedException;
import com.rometools.rome.io.WireFeedInput;

public class Atom10ParserTest {

    @Test
    public void testParseEntryCatchingXxe() throws IllegalArgumentException, JDOMException, IOException, FeedException {

        // @formatter:off
        final String content = join("",
            "<?xml  version=\"1.0\" encoding=\"ISO-8859-1\"?>" +
            "<!DOCTYPE foo [\n" +
            "   <!ELEMENT foo ANY >\n" +
            "   <!ENTITY xxe SYSTEM  \"file:///etc/passwd\" >]>" +
            "<entry xmlns=\"http://www.w3.org/2005/Atom\">" +
            "  <title>Hello &xxe;</title>" +
            "</entry>"
        );
        // @formatter:on

        final byte[] bytes = content.getBytes();
        final ByteArrayInputStream input = new ByteArrayInputStream(bytes);
        final Reader reader = new InputStreamReader(input);

        try {
            Atom10Parser.parseEntry(reader, null, Locale.ENGLISH);
            fail("DOCTYPE declarations must be rejected, just like in WireFeedInput");
        } catch (final JDOMParseException e) {
            assertTrue("Unexpected message: " + e.getMessage(), e.getMessage().contains("disallow-doctype-decl"));
        }

    }

    @Test
    public void testParseEntry() throws IllegalArgumentException, JDOMException, IOException, FeedException {

        // @formatter:off
        final String content =
            "<?xml  version=\"1.0\" encoding=\"ISO-8859-1\"?>" +
            "<entry xmlns=\"http://www.w3.org/2005/Atom\">" +
            "  <title>Hello World</title>" +
            "</entry>";
        // @formatter:on

        final byte[] bytes = content.getBytes();
        final ByteArrayInputStream input = new ByteArrayInputStream(bytes);
        final Reader reader = new InputStreamReader(input);

        final Entry entry = Atom10Parser.parseEntry(reader, null, Locale.ENGLISH);
        assertEquals("Hello World", entry.getTitle());

    }

    @Test
    public void testParseContentXmlBase() throws Exception {

        // @formatter:off
        final String xml =
            "<feed xmlns=\"http://www.w3.org/2005/Atom\">" +
            "  <entry>" +
            "    <content type=\"html\" xml:base=\"https://example.com/\">text</content>" +
            "  </entry>" +
            "</feed>";
        // @formatter:on

        final Feed feed = (Feed) new WireFeedInput().build(new StringReader(xml));

        assertEquals("https://example.com/", feed.getEntries().get(0).getContents().get(0).getXmlBase());

    }

}
