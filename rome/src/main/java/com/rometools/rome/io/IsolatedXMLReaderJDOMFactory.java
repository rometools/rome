package com.rometools.rome.io;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;

import org.jdom2.JDOMException;
import org.jdom2.input.sax.XMLReaderJDOMFactory;
import org.xml.sax.SAXException;
import org.xml.sax.XMLReader;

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
final class IsolatedXMLReaderJDOMFactory implements XMLReaderJDOMFactory {

    private final boolean validating;

    IsolatedXMLReaderJDOMFactory(final boolean validating) {
        this.validating = validating;
    }

    @Override
    public XMLReader createXMLReader() throws JDOMException {
        try {
            final SAXParserFactory factory = SAXParserFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setValidating(validating);
            return factory.newSAXParser().getXMLReader();
        } catch (final ParserConfigurationException | SAXException e) {
            throw new JDOMException("Could not create a SAX parser", e);
        }
    }

    @Override
    public boolean isValidating() {
        return validating;
    }

}
