package com.cwa.freshdocs.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Response of POST /map (see samples/map.json).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MapResponse(List<MapResult> results) {

    public MapResponse {
        results = results == null ? List.of() : List.copyOf(results);
    }

    /**
     * All discovered URLs, across every result, in API order.
     */
    public List<String> urls() {
        return results.stream()
                .filter(result -> result.content() != null)
                .flatMap(result -> result.content().links().stream())
                .map(MapLink::url)
                .toList();
    }
}
