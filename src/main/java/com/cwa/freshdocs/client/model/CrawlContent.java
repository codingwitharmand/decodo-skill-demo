package com.cwa.freshdocs.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * One page of GET /crawl/{id}?type=content. The API returns the crawled pages in the {@code url} field.
 *
 * @param pages the crawled pages of this result page
 * @param next  the URL of the next result page, absent on the last one
 * @param total the number of pages in the whole crawl
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CrawlContent(
        @JsonProperty("crawl_id") String crawlId,
        @JsonProperty("url") List<CrawlPage> pages,
        String next,
        int total) {

    public CrawlContent {
        pages = pages == null ? List.of() : List.copyOf(pages);
    }

    public boolean hasNext() {
        return next != null && !next.isBlank();
    }
}
