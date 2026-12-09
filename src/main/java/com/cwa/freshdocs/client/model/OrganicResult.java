package com.cwa.freshdocs.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * One organic search result.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OrganicResult(int rank, String title, String link, String description) {
}
