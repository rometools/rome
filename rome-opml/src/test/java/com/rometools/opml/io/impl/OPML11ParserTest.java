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

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.CoreMatchers.hasItems;
import static org.hamcrest.CoreMatchers.is;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.rometools.opml.feed.opml.Opml;
import com.rometools.opml.feed.opml.Outline;
import com.rometools.rome.feed.synd.SyndEntry;
import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.io.SyndFeedInput;
import com.rometools.rome.io.WireFeedInput;

public class OPML11ParserTest {

    private static final String RESOURCE = "opml_1.1.xml";

    private static Reader open() {
        return new InputStreamReader(OPML11ParserTest.class.getResourceAsStream("/" + RESOURCE), StandardCharsets.UTF_8);
    }

    @Test
    public void parsesHead() throws Exception {
        try (Reader reader = open()) {
            final Opml opml = (Opml) new WireFeedInput().build(reader);

            assertThat(opml.getFeedType(), is(equalTo("opml_1.1")));
            assertThat(opml.getTitle(), is(equalTo("Example Subscriptions")));
            assertThat(opml.getOwnerName(), is(equalTo("Example Owner")));
            assertThat(opml.getCreated().toInstant(), is(equalTo(Instant.parse("2006-04-25T19:19:28Z"))));
        }
    }

    @Test
    public void parsesOutlines() throws Exception {
        try (Reader reader = open()) {
            final Opml opml = (Opml) new WireFeedInput().build(reader);

            assertThat(opml.getOutlines().size(), is(equalTo(1)));
            final Outline group = opml.getOutlines().get(0);
            assertThat(group.getTitle(), is(equalTo("Subscriptions")));

            final List<Outline> children = group.getChildren();
            assertThat(children.size(), is(equalTo(2)));

            assertThat(children.get(0).getTitle(), is(equalTo("Example News")));
            assertThat(children.get(0).getType(), is(equalTo("rss")));
            assertThat(children.get(0).getHtmlUrl(), is(equalTo("https://example.com/news")));
            assertThat(children.get(0).getXmlUrl(), is(equalTo("https://example.com/news/rss")));

            assertThat(children.get(1).getTitle(), is(equalTo("Example Blog")));
            assertThat(children.get(1).getType(), is(equalTo("rss")));
            assertThat(children.get(1).getHtmlUrl(), is(equalTo("https://example.com/blog")));
            assertThat(children.get(1).getXmlUrl(), is(equalTo("https://example.com/blog/feed.xml")));
        }
    }

    @Test
    public void convertsToSyndFeed() throws Exception {
        try (Reader reader = open()) {
            final SyndFeed feed = new SyndFeedInput().build(reader);

            assertThat(feed.getFeedType(), is(equalTo("opml_1.1")));
            assertThat(feed.getTitle(), is(equalTo("Example Subscriptions")));
            assertThat(feed.getEntries().isEmpty(), is(false));

            final List<String> titles = new ArrayList<>();
            final List<String> links = new ArrayList<>();
            for (final SyndEntry entry : feed.getEntries()) {
                titles.add(entry.getTitle());
                links.add(entry.getLink());
            }
            assertThat(titles, hasItems("Example News", "Example Blog"));
            assertThat(links, hasItems("https://example.com/news", "https://example.com/blog"));
        }
    }

}
