package com.rometools.rome.io;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.StringReader;

import org.jdom2.Document;
import org.jdom2.input.JDOMParseException;
import org.junit.Test;

import com.rometools.rome.feed.synd.SyndFeed;

/**
 * Parses many feeds that each declare a large number of unique namespaces and
 * verifies that the retained heap does not keep growing, i.e. that namespaces
 * (or other parser state) are not accumulated across parses.
 */
public class IsolatedXMLReaderJDOMFactoryMemoryTest {

    private static final int FEED_SIZE = 512 * 1024;
    private static final int NS_PER_ITEM = 200;
    private static final int WARMUP_ITERATIONS = 10;
    private static final int ITERATIONS = 150;
    private static final long MAX_GROWTH_MB = 48;

    /** Value of xml.namespaces.max in the master rome.properties. */
    private static final int DEFAULT_LIMIT = 100;

    @Test
    public void parsingFeedsWithManyUniqueNamespacesDoesNotExhaustMemory() throws Exception {

        for (int i = 0; i < WARMUP_ITERATIONS; i++) {
            parse("w" + i + "-");
        }
        final long baselineMb = usedHeapMb();

        for (int i = 0; i < ITERATIONS; i++) {
            parse("r" + i + "-");
        }
        final long finalMb = usedHeapMb();

        final long growthMb = finalMb - baselineMb;
        assertTrue("Heap grew by " + growthMb + " MB (" + baselineMb + " -> " + finalMb + " MB) over " + ITERATIONS + " parses; namespaces seem to be retained",
                growthMb < MAX_GROWTH_MB);
    }

    private static void parse(final String tag) throws Exception {
        try {
            final SyndFeed feed = new SyndFeedInput().build(new StringReader(buildFeed(tag)));
            assertTrue(feed != null);
        } catch (final FeedException expected) {
            // feeds exceeding the namespace limit are rejected
        }
    }

    @Test
    public void feedWithTooManyNamespacesIsRejected() throws Exception {
        try {
            new SyndFeedInput().build(new StringReader(buildFeed("rej-")));
            fail("Feed with too many namespaces must be rejected");
        } catch (final ParsingFeedException expected) {
            // expected
        }
    }

    @Test
    public void feedWithFewNamespacesIsAccepted() throws Exception {
        final String xml = "<?xml version=\"1.0\"?><rss version=\"2.0\" xmlns:a=\"urn:a\" xmlns:b=\"urn:b\"><channel><title>t</title><link>http://x</link><description>d</description></channel></rss>";
        assertTrue(new SyndFeedInput().build(new StringReader(xml)) != null);
    }

    @Test
    public void repeatedDeclarationOfSameNamespaceIsCountedOnce() throws Exception {
        final StringBuilder xml = feedStart();
        for (int i = 0; i < 1000; i++) {
            xml.append("<item xmlns:m=\"urn:media\"/>");
        }
        assertNotNull(new WireFeedInput().build(new StringReader(feedEnd(xml))));
    }

    @Test
    public void limitIsAppliedToDistinctNamespacePairs() throws Exception {
        assertNotNull(parseWithLimit(5, feedWithNamespaces(5)));
        try {
            parseWithLimit(5, feedWithNamespaces(6));
            fail("6 distinct namespaces must exceed the limit of 5");
        } catch (final JDOMParseException expected) {
            assertTrue(expected.getMessage(), expected.getMessage().contains("xml.namespaces.max"));
            assertTrue(expected.getMessage(), expected.getMessage().contains("rome.properties"));
            assertEquals(1, expected.getLineNumber());
        }
    }

    @Test
    public void samePrefixWithDifferentUrisCountsSeparately() throws Exception {
        final StringBuilder xml = feedStart();
        xml.append("<item xmlns:p=\"urn:1\"/><item xmlns:p=\"urn:2\"/><item xmlns:p=\"urn:3\"/>");
        try {
            parseWithLimit(2, feedEnd(xml));
            fail("3 distinct prefix/URI pairs must exceed the limit of 2");
        } catch (final JDOMParseException expected) {
            // expected
        }
    }

    @Test
    public void countIsResetForEveryParse() throws Exception {
        final SAXBuilder builder = new SAXBuilder(new IsolatedXMLReaderJDOMFactory(false, 5));
        for (int i = 0; i < 3; i++) {
            assertNotNull(builder.build(new StringReader(feedWithNamespaces(5))));
        }
    }

    @Test
    public void negativeLimitDisablesTheCheck() throws Exception {
        assertNotNull(parseWithLimit(-1, feedWithNamespaces(500)));
    }

    @Test
    public void defaultLimitIsApplied() throws Exception {
        final WireFeedInput input = new WireFeedInput();
        assertNotNull(input.build(new StringReader(feedWithNamespaces(DEFAULT_LIMIT))));
        try {
            input.build(new StringReader(feedWithNamespaces(DEFAULT_LIMIT + 1)));
            fail("Default limit must be enforced");
        } catch (final ParsingFeedException expected) {
            // expected
        }
    }

    private static Document parseWithLimit(final int limit, final String xml) throws Exception {
        return new SAXBuilder(new IsolatedXMLReaderJDOMFactory(false, limit)).build(new StringReader(xml));
    }

    @Test
    public void limitIsReadFromRomeProperties() {
        assertEquals(DEFAULT_LIMIT, IsolatedXMLReaderJDOMFactory.getMaxNamespacesProperty());
    }

    @Test
    @SuppressWarnings("deprecation")
    public void deprecatedSaxBuilderAppliesConfiguredLimit() throws Exception {
        final SAXBuilder builder = new SAXBuilder(false);
        assertNotNull(builder.build(new StringReader(feedWithNamespaces(DEFAULT_LIMIT))));
        try {
            builder.build(new StringReader(feedWithNamespaces(DEFAULT_LIMIT + 1)));
            fail("Configured limit must be enforced");
        } catch (final org.jdom2.input.JDOMParseException expected) {
            // expected
        }
    }

    private static StringBuilder feedStart() {
        return new StringBuilder("<?xml version=\"1.0\"?><rss version=\"2.0\"><channel><title>t</title><link>http://x</link><description>d</description>");
    }

    private static String feedEnd(final StringBuilder xml) {
        return xml.append("</channel></rss>").toString();
    }

    private static String feedWithNamespaces(final int count) {
        final StringBuilder xml = feedStart();
        // at most 50 declarations per element (the JDK limits attributes per element)
        for (int i = 0; i < count; i++) {
            if (i % 50 == 0) {
                xml.append(i == 0 ? "" : "/>").append("<item");
            }
            xml.append(" xmlns:p").append(i).append("=\"urn:distinct:").append(i).append('"');
        }
        if (count > 0) {
            xml.append("/>");
        }
        return feedEnd(xml);
    }

    private static String buildFeed(final String tag) {
        final StringBuilder xml = new StringBuilder(FEED_SIZE + 1024);
        xml.append("<?xml version=\"1.0\"?>");
        xml.append("<rss version=\"2.0\"><channel>");
        xml.append("<title>t</title><link>http://x</link><description>d</description>");

        int uri = 0;
        while (xml.length() < FEED_SIZE) {
            xml.append("<item>");
            for (int i = 0; i < NS_PER_ITEM; i++) {
                xml.append("<x xmlns:p").append(i).append("=\"urn:").append(tag).append(uri).append("\"/>");
                uri++;
            }
            xml.append("</item>");
        }

        xml.append("</channel></rss>");
        return xml.toString();
    }

    private static long usedHeapMb() {
        final Runtime runtime = Runtime.getRuntime();
        for (int i = 0; i < 5; i++) {
            System.gc();
        }
        return (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);
    }
}
