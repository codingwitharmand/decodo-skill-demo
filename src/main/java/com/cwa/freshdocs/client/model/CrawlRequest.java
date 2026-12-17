package com.cwa.freshdocs.client.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Body of POST /crawl.
 *
 * @param url         the start URL
 * @param limit       the maximum number of pages to crawl
 * @param selectPaths regexes a URL path must match to be crawled; omitted when empty
 * @param jsRetry     whether a page that needs JavaScript is retried once with rendering
 * @param output      the content format of the crawled pages
 */
public record CrawlRequest(
        String url,
        int limit,
        @JsonProperty("select_paths") @JsonInclude(JsonInclude.Include.NON_EMPTY) List<String> selectPaths,
        @JsonProperty("JS_retry") boolean jsRetry,
        String output) {

    public static final String MARKDOWN = "markdown";

    public CrawlRequest {
        selectPaths = selectPaths == null ? List.of() : List.copyOf(selectPaths);
    }

    public static CrawlRequest markdown(String url, int limit, List<String> selectPaths) {
        return new CrawlRequest(url, limit, selectPaths, true, MARKDOWN);
    }
}
