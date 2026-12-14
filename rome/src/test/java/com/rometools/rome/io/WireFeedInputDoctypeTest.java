package com.rometools.rome.io;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.fail;

import java.io.StringReader;
import java.util.Locale;

import org.junit.Test;

/**
 * Verifies that the doctype setting of one {@link WireFeedInput} neither
 * depends on nor influences the setting of other instances (the XML parser
 * features must not be shared between them).
 */
public class WireFeedInputDoctypeTest {

    private static final String FEED_WITH_DOCTYPE = "<?xml version=\"1.0\"?>\n"
            + "<!DOCTYPE rss PUBLIC \"-//Netscape Communications//DTD RSS 0.91//EN\" \"http://my.netscape.com/publish/formats/rss-0.91.dtd\">\n"
            + "<rss version=\"0.91\"><channel><title>t</title><link>http://example.com/</link><description>d</description></channel></rss>";

    private static WireFeedInput input(final boolean validate, final boolean allowDoctypes) {
        final WireFeedInput input = new WireFeedInput(validate, Locale.US);
        input.setAllowDoctypes(allowDoctypes);
        return input;
    }

    private static void assertRejected(final WireFeedInput input) throws FeedException {
        try {
            input.build(new StringReader(FEED_WITH_DOCTYPE));
            fail("Doctype must be rejected");
        } catch (final ParsingFeedException expected) {
            // expected
        }
    }

    private static void assertAccepted(final WireFeedInput input) throws FeedException {
        assertNotNull(input.build(new StringReader(FEED_WITH_DOCTYPE)));
    }

    @Test
    public void doctypesAreRejectedByDefault() throws Exception {
        assertRejected(new WireFeedInput());
    }

    @Test
    public void allowingDoctypesAfterForbiddingThemWorks() throws Exception {
        assertRejected(input(false, false));
        assertAccepted(input(false, true));
    }

    @Test
    public void forbiddingDoctypesAfterAllowingThemWorks() throws Exception {
        assertAccepted(input(false, true));
        assertRejected(input(false, false));
    }

    @Test
    public void validatingInputAlsoHonoursTheSetting() throws Exception {
        assertRejected(input(true, false));
        assertAccepted(input(true, true));
    }

}
