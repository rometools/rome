/*
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */
package com.rometools.rome.io;

import java.io.ByteArrayInputStream;

import org.jdom2.JDOMException;
import org.xml.sax.EntityResolver;
import org.xml.sax.InputSource;
import org.xml.sax.SAXNotRecognizedException;
import org.xml.sax.SAXNotSupportedException;
import org.xml.sax.XMLReader;

/**
 * Central factory that creates hardened {@link SAXBuilder}s (XXE protection)
 * for all of Rome's XML parsing. Intended for use by Rome's own parsers; it is
 * not general-purpose API.
 */
public final class SAXBuilderFactory {

    private static final InputSource EMPTY_INPUTSOURCE = new InputSource(new ByteArrayInputStream(new byte[0]));

    private static final EntityResolver RESOLVER = new EntityResolver() {
        @Override
        public InputSource resolveEntity(String publicId, String systemId) {
            if (systemId != null && systemId.endsWith(".dtd")) {
                return EMPTY_INPUTSOURCE;
            }
            return null;
        }
    };

    private SAXBuilderFactory() {
    }

    /**
     * Creates and sets up a {@link SAXBuilder} for parsing, with external entities
     * and external DTDs disabled and, unless allowed, doctype declarations
     * disallowed.
     *
     * @param validate      whether the parser should validate
     * @param allowDoctypes whether doctype declarations are allowed
     * @return a new SAXBuilder
     */
    public static SAXBuilder createSAXBuilder(final boolean validate, final boolean allowDoctypes) {

        final SAXBuilder saxBuilder = new SAXBuilder(new IsolatedXMLReaderJDOMFactory(validate));
        saxBuilder.setEntityResolver(RESOLVER);

        // This code is needed to fix the security problem outlined in
        // http://www.securityfocus.com/archive/1/297714
        //
        // Unfortunately there isn't an easy way to check if an XML parser supports a
        // particular feature, so we need to set it and catch the exception if it fails.
        // We also need to subclass the JDom SAXBuilder class in order to get access to
        // the underlying SAX parser - otherwise the features don't get set until we are
        // already building the document, by which time it's too late to fix the
        // problem.
        //
        // Crimson is one parser which is known not to support these features.
        try {
            final XMLReader parser = saxBuilder.createParser();
            setFeature(saxBuilder, parser, "http://xml.org/sax/features/external-general-entities", false);
            setFeature(saxBuilder, parser, "http://xml.org/sax/features/external-parameter-entities", false);
            setFeature(saxBuilder, parser, "http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            setFeature(saxBuilder, parser, "http://apache.org/xml/features/disallow-doctype-decl", !allowDoctypes);
        } catch (final JDOMException e) {
            throw new IllegalStateException("JDOM could not create a SAX parser", e);
        }

        saxBuilder.setExpandEntities(false);

        return saxBuilder;
    }

    private static void setFeature(final SAXBuilder saxBuilder, final XMLReader parser, final String feature, final boolean value) {
        if (isFeatureSupported(parser, feature, value)) {
            saxBuilder.setFeature(feature, value);
        }
    }

    private static boolean isFeatureSupported(final XMLReader parser, final String feature, final boolean value) {
        try {
            parser.setFeature(feature, value);
            return true;
        } catch (final SAXNotRecognizedException e) {
            return false;
        } catch (final SAXNotSupportedException e) {
            return false;
        }
    }

}
