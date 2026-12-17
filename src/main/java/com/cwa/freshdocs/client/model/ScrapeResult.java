package com.cwa.freshdocs.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * One scraped page.
 *
 * @param statusCode the HTTP status the target site answered with
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ScrapeResult(String content, @JsonProperty("status_code") int statusCode) {
}
