package com.rometools.rome.io;

import java.util.HashSet;
import java.util.Set;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;

import org.jdom2.JDOMException;
import org.jdom2.input.sax.XMLReaderJDOMFactory;
import org.xml.sax.Locator;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import org.xml.sax.XMLReader;
import org.xml.sax.helpers.XMLFilterImpl;

import com.rometools.rome.io.impl.PropertiesLoader;

/**
 * An {@link XMLReaderJDOMFactory} that creates every XMLReader from its own,
 * new {@link SAXParserFactory}, so that features configured on one reader can
 * never leak into other readers.
 * <p>
 * The shared JDOM factories ({@code XMLReaders.NONVALIDATING} and
 * {@code XMLReaders.DTDVALIDATING}) hold a single SAXParserFactory. With Java
 * 25 it was observed that a reader created from a SAXParserFactory inherits the
 * {@code http://apache.org/xml/features/disallow-doctype-decl} setting of
 * readers that were created from the same factory before (Java 8 did not show
 * this). According to the JDK sources this appears to be caused by these
 * readers sharing the factory's internal {@code XMLSecurityManager}, into which
 * {@code XMLReader.setFeature(...)} writes. This is JDK implementation behavior
 * and not documented API. Using a separate SAXParserFactory per reader avoids
 * it, so allowing or disallowing doctypes for one parse cannot affect another.
 */
final class SecureXMLReaderJDOMFactory implements XMLReaderJDOMFactory {

    /**
     * Key in rome.properties for the maximum number of distinct namespace
     * declarations per feed.
     */
    private static final String MAX_NAMESPACES_PROPERTY = "xml.namespaces.max";

    private final boolean validating;
    private final int maxNamespaces;

    SecureXMLReaderJDOMFactory(final boolean validating) {
        this(validating, getMaxNamespacesProperty());
    }

    /**
     * Creates a factory with an explicit limit instead of the configured one.
     * <p>
     * Only intended for tests, which need other limits than the global default from
     * rome.properties to check edge cases. Production code must use
     * {@link #IsolatedXMLReaderJDOMFactory(boolean)}.
     *
     * @param validating    whether the created readers validate
     * @param maxNamespaces the limit, a negative value means unlimited
     */
    SecureXMLReaderJDOMFactory(final boolean validating, final int maxNamespaces) {
        this.validating = validating;
        this.maxNamespaces = maxNamespaces;
    }

    @Override
    public XMLReader createXMLReader() throws JDOMException {
        try {
            final SAXParserFactory factory = SAXParserFactory.newInstance();
            try { factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true); } catch (Exception xmlConfigError) { throw new IllegalStateException(xmlConfigError); }
            try { factory.setFeature("http://xml.org/sax/features/external-general-entities", false); } catch (Exception xmlConfigError) {  }
            try { factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false); } catch (Exception xmlConfigError) {  }
            factory.setNamespaceAware(true);
            factory.setValidating(validating);
            final XMLReader reader = factory.newSAXParser().getXMLReader();
            return maxNamespaces < 0 ? reader : new NamespaceLimitingFilter(reader, maxNamespaces);
        } catch (final ParserConfigurationException | SAXException e) {
            throw new JDOMException("Could not create a SAX parser", e);
        }
    }

    @Override
    public boolean isValidating() {
        return validating;
    }

    /**
     * Reads {@value #MAX_NAMESPACES_PROPERTY} from the rome.properties files. The
     * master file provides the default, a rome.properties file on the classpath
     * overrides it (the last one wins).
     *
     * @return the configured limit, a negative value means unlimited
     */
    static int getMaxNamespacesProperty() {
        return PropertiesLoader.getPropertiesLoader().getIntProperty(MAX_NAMESPACES_PROPERTY);
    }

    /**
     * Aborts parsing when a document declares more namespaces than allowed.
     * <p>
     * JDOM keeps every namespace it ever sees in a static, strongly referenced
     * cache ({@code Namespace.getNamespace}) that can never be cleared. A feed with
     * a huge number of unique namespace declarations would therefore fill the heap
     * permanently.
     */
    private static final class NamespaceLimitingFilter extends XMLFilterImpl {

        private final Set<String> declared = new HashSet<>();
        private final int max;
        private Locator locator;

        NamespaceLimitingFilter(final XMLReader parent, final int max) {
            super(parent);
            this.max = max;
        }

        @Override
        public void startDocument() throws SAXException {
            this.declared.clear();
            super.startDocument();
        }

        @Override
        public void setDocumentLocator(final Locator locator) {
            this.locator = locator;
            super.setDocumentLocator(locator);
        }

        @Override
        public void startPrefixMapping(final String prefix, final String uri) throws SAXException {
            if (this.declared.add(prefix + "\u0000" + uri) && this.declared.size() > this.max) {
                final String format = "Document declares more than %d distinct namespaces. If your feeds legitimately need more namespaces, you can raise the limit with the property '%s' in a rome.properties file on the classpath (a negative value disables it). The limit is configured globally and applied to each feed separately.";
                final String message = String.format(format, this.max, MAX_NAMESPACES_PROPERTY);
                throw new SAXParseException(message, this.locator);
            }
            super.startPrefixMapping(prefix, uri);
        }

    }

}
