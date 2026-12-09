package com.cwa.freshdocs.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Links discovered on a mapped site.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MapContent(List<MapLink> links, int total) {

    public MapContent {
        links = links == null ? List.of() : List.copyOf(links);
    }
}
