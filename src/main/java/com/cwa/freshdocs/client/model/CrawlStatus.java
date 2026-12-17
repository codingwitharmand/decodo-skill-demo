package com.cwa.freshdocs.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Response of GET /crawl/{id}/status.
 *
 * @param status    pending, done, truncated, cancelled or faulted
 * @param reason    why a crawl was truncated, e.g. max_duration
 * @param completed the number of pages scraped so far
 * @param failed    the number of pages that could not be scraped
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CrawlStatus(String status, String reason, int completed, int failed) {

    public static final String PENDING = "pending";
    public static final String FAULTED = "faulted";

    public boolean isPending() {
        return PENDING.equals(status);
    }

    public boolean isFaulted() {
        return FAULTED.equals(status);
    }
}
