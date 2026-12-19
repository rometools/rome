package com.rometools.rome.io.impl;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.StringReader;

import org.junit.Test;

import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.io.SyndFeedInput;

/**
 * Tests parsing of base64 encoded content in Atom 0.3 feeds.
 */
public class Atom03ParserBase64Test {

    private static final String EXPECTED = "Example <b>Atom</b>";

    private static String parseBase64Content(final String text) throws Exception {
        // @formatter:off
        final String feed =
            "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n" +
            "<feed version=\"0.3\" xmlns=\"http://purl.org/atom/ns#\">\n" +
            "  <title>Feed</title>\n" +
            "  <modified>2000-01-01T00:00:00Z</modified>\n" +
            "  <entry>\n" +
            "    <title>Entry</title>\n" +
            "    <id>urn:entry</id>\n" +
            "    <issued>2000-01-01T00:00:00Z</issued>\n" +
            "    <modified>2000-01-01T00:00:00Z</modified>\n" +
            "    <content type=\"text/html\" mode=\"base64\">" + text + "</content>\n" +
            "  </entry>\n" +
            "</feed>\n";
        // @formatter:on
        final SyndFeed syndFeed = new SyndFeedInput().build(new StringReader(feed));
        return syndFeed.getEntries().get(0).getContents().get(0).getValue();
    }

    @Test
    public void base64ContentOnOneLine() throws Exception {
        assertThat(parseBase64Content("RXhhbXBsZSA8Yj5BdG9tPC9iPg==")).isEqualTo(EXPECTED);
    }

    @Test
    public void base64ContentSurroundedByLineBreaksAndIndentation() throws Exception {
        assertThat(parseBase64Content("\n      RXhhbXBsZSA8Yj5BdG9tPC9iPg==\n    ")).isEqualTo(EXPECTED);
    }

    @Test
    public void base64ContentWrappedOverSeveralLines() throws Exception {
        assertThat(parseBase64Content("\n      RXhhbXBs\n      ZSA8Yj5B\n      dG9tPC9i\n      Pg==\n    ")).isEqualTo(EXPECTED);
    }

    @Test
    public void base64ContentWithoutPadding() throws Exception {
        assertThat(parseBase64Content("\n      RXhhbXBsZSA8Yj5BdG9tPC9iPg\n    ")).isEqualTo(EXPECTED);
    }

}
