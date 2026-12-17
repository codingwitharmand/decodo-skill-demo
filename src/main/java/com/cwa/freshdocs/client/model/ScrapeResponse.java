package com.cwa.freshdocs.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Response of POST /scrape.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ScrapeResponse(List<ScrapeResult> results) {

    public ScrapeResponse {
        results = results == null ? List.of() : List.copyOf(results);
    }
}
