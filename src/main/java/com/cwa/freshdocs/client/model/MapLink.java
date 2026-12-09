package com.cwa.freshdocs.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * A single discovered URL.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MapLink(String url) {
}
