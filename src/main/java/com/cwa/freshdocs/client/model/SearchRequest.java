package com.cwa.freshdocs.client.model;

/**
 * Body of POST /search.
 */
public record SearchRequest(String query, int limit) {
}
