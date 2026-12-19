/*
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
 */
package com.rometools.opml.io.impl;

import java.util.Locale;

import org.jdom2.Document;
import org.jdom2.Element;

import com.rometools.rome.feed.WireFeed;
import com.rometools.rome.io.FeedException;

/**
 * Parser for OPML 1.1 documents. OPML 1.1 has the same structure as OPML 1.0.
 */
public class OPML11Parser extends OPML10Parser {

    public OPML11Parser() {
        super("opml_1.1");
    }

    @Override
    public boolean isMyType(final Document document) {
        final Element e = document.getRootElement();
        return e.getName().equals("opml") && "1.1".equals(e.getAttributeValue("version"));
    }

    @Override
    public WireFeed parse(final Document document, final boolean validate, final Locale locale) throws IllegalArgumentException, FeedException {
        final WireFeed feed = super.parse(document, validate, locale);
        feed.setFeedType("opml_1.1");
        return feed;
    }

}
