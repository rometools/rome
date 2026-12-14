package com.rometools.rome.io;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.atomic.AtomicInteger;

import org.jdom2.Document;
import org.jdom2.JDOMException;
import org.jdom2.input.JDOMParseException;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * Checks every attack vector that {@link SAXBuilderFactory} is supposed to
 * defend against.
 * <p>
 * "External resource" vectors are verified with a listener on the loopback
 * interface: if the parser tried to load the resource, it would open a
 * connection to it.
 */
public class SAXBuilderFactoryTest {

    private static final String DISALLOW_DOCTYPE = "disallow-doctype-decl";

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    /**
     * Loopback listener that counts and immediately closes every incoming
     * connection, so a parser that is not protected fails the test instead of
     * waiting for an answer.
     */
    private static final class Listener implements AutoCloseable {

        private final ServerSocket server;
        private final AtomicInteger connections = new AtomicInteger();

        Listener() throws IOException {
            server = new ServerSocket(0, 10, InetAddress.getLoopbackAddress());
            final Thread thread = new Thread(() -> {
                try {
                    while (true) {
                        final Socket socket = server.accept();
                        connections.incrementAndGet();
                        socket.close();
                    }
                } catch (final IOException e) {
                    // server closed
                }
            });
            thread.setDaemon(true);
            thread.start();
        }

        String url(final String path) {
            return "http://" + server.getInetAddress().getHostAddress() + ":" + server.getLocalPort() + path;
        }

        void assertNoConnection() throws InterruptedException {
            Thread.sleep(300); // give the accept thread time to register a late connection
            assertEquals("The parser tried to load an external resource", 0, connections.get());
        }

        @Override
        public void close() throws IOException {
            server.close();
        }

    }

    private static Document parse(final String xml, final boolean allowDoctypes) throws JDOMException, IOException {
        return SAXBuilderFactory.createSAXBuilder(false, allowDoctypes).build(new StringReader(xml));
    }

    /**
     * Parses and ignores parse errors: refusing to parse is fine, loading resources
     * is not.
     */
    private static void parseIgnoringErrors(final String xml) {
        try {
            parse(xml, true);
        } catch (final JDOMException | IOException e) {
            // acceptable
        }
    }

    private static void assertDoctypeRejected(final String xml) throws IOException {
        try {
            parse(xml, false);
            fail("DOCTYPE must be rejected");
        } catch (final JDOMParseException e) {
            assertTrue("Unexpected message: " + e.getMessage(), e.getMessage().contains(DISALLOW_DOCTYPE));
        } catch (final JDOMException e) {
            fail("Unexpected exception: " + e);
        }
    }

    // ---- DOCTYPE is rejected by default

    @Test
    public void rejectsPlainDoctype() throws IOException {
        assertDoctypeRejected("<!DOCTYPE foo><foo/>");
    }

    @Test
    public void rejectsExternalGeneralEntity() throws IOException {
        assertDoctypeRejected("<!DOCTYPE foo [<!ENTITY xxe SYSTEM \"file:///etc/passwd\">]><foo>&xxe;</foo>");
    }

    @Test
    public void rejectsExternalParameterEntity() throws IOException {
        assertDoctypeRejected("<!DOCTYPE foo [<!ENTITY % p SYSTEM \"file:///etc/passwd\"> %p;]><foo/>");
    }

    @Test
    public void rejectsExternalDtd() throws IOException {
        assertDoctypeRejected("<!DOCTYPE foo SYSTEM \"http://127.0.0.1/evil.dtd\"><foo/>");
    }

    @Test
    public void rejectsEntityExpansionBomb() throws IOException {
        assertDoctypeRejected(bomb());
    }

    // ---- Even if DOCTYPEs are allowed, external resources are not loaded

    @Test
    public void allowedDoctypeIsAccepted() throws JDOMException, IOException {
        final Document doc = parse("<!DOCTYPE foo [<!ENTITY a \"b\">]><foo/>", true);
        assertEquals("foo", doc.getRootElement().getName());
    }

    @Test
    public void doesNotReadExternalGeneralEntityFile() throws JDOMException, IOException {

        final File secret = tmp.newFile("secret.txt");
        Files.write(secret.toPath(), "TOP-SECRET-CONTENT".getBytes(StandardCharsets.UTF_8));

        final String xml = "<!DOCTYPE foo [<!ENTITY xxe SYSTEM \"" + secret.toURI() + "\">]><foo>&xxe;</foo>";

        try {
            final Document doc = parse(xml, true);
            assertFalse(doc.getRootElement().getValue().contains("TOP-SECRET-CONTENT"));
        } catch (final JDOMParseException e) {
            // refusing to parse is fine as well, the content just must not show up
            assertFalse(String.valueOf(e.getMessage()).contains("TOP-SECRET-CONTENT"));
        }

    }

    @Test(timeout = 20000)
    public void doesNotLoadExternalGeneralEntityOverNetwork() throws Exception {
        try (Listener listener = new Listener()) {
            parseIgnoringErrors("<!DOCTYPE foo [<!ENTITY xxe SYSTEM \"" + listener.url("/entity") + "\">]><foo>&xxe;</foo>");
            listener.assertNoConnection();
        }
    }

    @Test(timeout = 20000)
    public void doesNotLoadExternalParameterEntity() throws Exception {
        try (Listener listener = new Listener()) {
            parseIgnoringErrors("<!DOCTYPE foo [<!ENTITY % p SYSTEM \"" + listener.url("/param") + "\"> %p;]><foo/>");
            listener.assertNoConnection();
        }
    }

    @Test(timeout = 20000)
    public void doesNotLoadExternalDtd() throws Exception {
        try (Listener listener = new Listener()) {
            parseIgnoringErrors("<!DOCTYPE foo SYSTEM \"" + listener.url("/evil.dtd") + "\"><foo/>");
            listener.assertNoConnection();
        }
    }

    @Test(timeout = 20000)
    public void doesNotLoadExternalDtdWithoutDtdExtension() throws Exception {
        // the entity resolver only short-circuits ".dtd" system ids, the parser feature
        // must cover the rest
        try (Listener listener = new Listener()) {
            parseIgnoringErrors("<!DOCTYPE foo SYSTEM \"" + listener.url("/evil") + "\"><foo/>");
            listener.assertNoConnection();
        }
    }

    @Test(timeout = 20000)
    public void doesNotExpandEntityBomb() throws IOException {
        try {
            final Document doc = parse(bomb(), true);
            assertTrue("Entities were expanded", doc.getRootElement().getValue().length() < 1000);
        } catch (final JDOMException e) {
            // refusing to expand is fine as well
        }
    }

    // ---- Settings of one builder do not leak into another

    @Test
    public void validatingBuilderHonoursTheDoctypeSetting() throws JDOMException, IOException {
        final String xml = "<!DOCTYPE foo><foo/>";

        try {
            SAXBuilderFactory.createSAXBuilder(true, false).build(new StringReader(xml));
            fail("DOCTYPE must be rejected");
        } catch (final JDOMParseException e) {
            assertTrue(e.getMessage().contains(DISALLOW_DOCTYPE));
        }

        // a validating parser reports a missing DTD declaration as error, but the DOCTYPE itself is accepted
        try {
            SAXBuilderFactory.createSAXBuilder(true, true).build(new StringReader(xml));
        } catch (final JDOMParseException e) {
            assertFalse(e.getMessage().contains(DISALLOW_DOCTYPE));
        }
    }

    @Test
    public void builderSettingsAreIsolated() throws JDOMException, IOException {
        final String xml = "<!DOCTYPE foo><foo/>";

        final SAXBuilder strict1 = SAXBuilderFactory.createSAXBuilder(false, false);
        final SAXBuilder lenient = SAXBuilderFactory.createSAXBuilder(false, true);
        final SAXBuilder strict2 = SAXBuilderFactory.createSAXBuilder(false, false);

        lenient.build(new StringReader(xml));

        for (final SAXBuilder strict : new SAXBuilder[] { strict1, strict2 }) {
            try {
                strict.build(new StringReader(xml));
                fail("DOCTYPE must be rejected");
            } catch (final JDOMParseException e) {
                assertTrue(e.getMessage().contains(DISALLOW_DOCTYPE));
            }
        }
    }

    private static String bomb() {
        final StringBuilder sb = new StringBuilder("<!DOCTYPE lolz [<!ENTITY lol \"lol\">");
        for (int i = 1; i <= 9; i++) {
            sb.append("<!ENTITY lol").append(i).append(" \"");
            final String prev = i == 1 ? "lol" : "lol" + (i - 1);
            for (int j = 0; j < 10; j++) {
                sb.append("&").append(prev).append(";");
            }
            sb.append("\">");
        }
        sb.append("]><lolz>&lol9;</lolz>");
        return sb.toString();
    }

}
