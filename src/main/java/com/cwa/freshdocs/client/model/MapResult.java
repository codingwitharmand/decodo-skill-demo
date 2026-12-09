package com.cwa.freshdocs.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * One mapped site.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MapResult(
        MapContent content,
        @JsonProperty("status_code") int statusCode,
        String url,
        @JsonProperty("map_id") String mapId) {
}
