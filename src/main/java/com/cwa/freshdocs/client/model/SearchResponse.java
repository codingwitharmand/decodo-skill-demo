package com.cwa.freshdocs.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Response of POST /search (see samples/search.json). Only the fields we use are mapped.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SearchResponse(String status, List<OrganicResult> organic) {

    public SearchResponse {
        organic = organic == null ? List.of() : List.copyOf(organic);
    }
}
