package com.cwa.freshdocs.client;

import com.cwa.freshdocs.client.model.MapRequest;
import com.cwa.freshdocs.client.model.MapResponse;
import com.cwa.freshdocs.client.model.SearchRequest;
import com.cwa.freshdocs.client.model.SearchResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Thin client for the Decodo Web Data API.
 */
@Component
public class DecodoClient {

    private final RestClient restClient;

    public DecodoClient(RestClient decodoRestClient) {
        this.restClient = decodoRestClient;
    }

    public SearchResponse search(String query, int limit) {
        return post("/search", new SearchRequest(query, limit), SearchResponse.class);
    }

    public MapResponse map(String url) {
        return post("/map", new MapRequest(url), MapResponse.class);
    }

    private <T> T post(String path, Object body, Class<T> responseType) {
        return restClient.post()
                .uri(path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(responseType);
    }
}
