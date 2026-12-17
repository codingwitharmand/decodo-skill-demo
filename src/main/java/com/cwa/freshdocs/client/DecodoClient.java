package com.cwa.freshdocs.client;

import com.cwa.freshdocs.client.model.CrawlContent;
import com.cwa.freshdocs.client.model.CrawlJob;
import com.cwa.freshdocs.client.model.CrawlRequest;
import com.cwa.freshdocs.client.model.CrawlStatus;
import com.cwa.freshdocs.client.model.MapRequest;
import com.cwa.freshdocs.client.model.MapResponse;
import com.cwa.freshdocs.client.model.ScrapeRequest;
import com.cwa.freshdocs.client.model.ScrapeResponse;
import com.cwa.freshdocs.client.model.SearchRequest;
import com.cwa.freshdocs.client.model.SearchResponse;
import com.cwa.freshdocs.config.DecodoProperties;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.util.Objects;

/**
 * Thin client for the Decodo Web Data API.
 */
@Component
public class DecodoClient {

    private final RestClient restClient;
    private final URI baseUri;

    public DecodoClient(RestClient decodoRestClient, DecodoProperties properties) {
        this.restClient = decodoRestClient;
        this.baseUri = URI.create(properties.baseUrl());
    }

    public SearchResponse search(String query, int limit) {
        return post("/search", new SearchRequest(query, limit), SearchResponse.class);
    }

    public MapResponse map(String url) {
        return post("/map", new MapRequest(url), MapResponse.class);
    }

    public ScrapeResponse scrape(String url) {
        return post("/scrape", ScrapeRequest.renderedMarkdown(url), ScrapeResponse.class);
    }

    public CrawlJob startCrawl(CrawlRequest request) {
        return post("/crawl", request, CrawlJob.class);
    }

    public CrawlStatus crawlStatus(String crawlId) {
        return restClient.get()
                .uri("/crawl/{id}/status", crawlId)
                .retrieve()
                .body(CrawlStatus.class);
    }

    /**
     * Reads the first page of a crawl's content.
     */
    public CrawlContent crawlContent(String crawlId) {
        return restClient.get()
                .uri("/crawl/{id}?type=content", crawlId)
                .retrieve()
                .body(CrawlContent.class);
    }

    /**
     * Reads the next page of a crawl's content, from the {@code next} URL of the previous page.
     * The URL must point to the Decodo API, so the API key is never sent anywhere else.
     */
    public CrawlContent crawlContentPage(String nextUrl) {
        URI next = URI.create(nextUrl);
        if (!sameOrigin(next)) {
            throw new RestClientException("refusing to follow a 'next' link outside the Decodo API: " + nextUrl);
        }
        return restClient.get()
                .uri(next)
                .retrieve()
                .body(CrawlContent.class);
    }

    private boolean sameOrigin(URI uri) {
        return uri.isAbsolute()
                && Objects.equals(uri.getScheme(), baseUri.getScheme())
                && Objects.equals(uri.getHost(), baseUri.getHost())
                && uri.getPort() == baseUri.getPort();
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
