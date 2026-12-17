package com.cwa.freshdocs.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response of POST /crawl: the crawl was accepted and runs in the background.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CrawlJob(@JsonProperty("crawl_id") String crawlId, String status) {
}
