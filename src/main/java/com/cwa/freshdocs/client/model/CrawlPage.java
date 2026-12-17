package com.cwa.freshdocs.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * One crawled page, as returned by GET /crawl/{id}?type=content.
 *
 * @param content      the page content, absent when the page failed
 * @param contentError why the page failed, if it did
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CrawlPage(
        String url,
        String status,
        int depth,
        String content,
        @JsonProperty("content_error") String contentError) {

    public boolean hasContent() {
        return content != null && !content.isBlank();
    }
}
