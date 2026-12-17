package com.cwa.freshdocs.client;

import com.cwa.freshdocs.client.model.CrawlContent;
import com.cwa.freshdocs.client.model.CrawlJob;
import com.cwa.freshdocs.client.model.CrawlPage;
import com.cwa.freshdocs.client.model.CrawlRequest;
import com.cwa.freshdocs.client.model.CrawlStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Runs a crawl from start to finish: starts it, waits while it is pending, then reads every page of content.
 */
@Component
public class Crawler {

    static final Duration POLL_INTERVAL = Duration.ofSeconds(5);

    /**
     * Waits between two status checks. Replaced in tests so they do not sleep.
     */
    @FunctionalInterface
    interface Sleeper {
        void sleep(Duration duration) throws InterruptedException;
    }

    /**
     * The outcome of a crawl.
     *
     * @param status the final status: done, truncated or cancelled
     * @param pages  every page the crawl returned, including failed ones
     */
    public record Result(String crawlId, String status, List<CrawlPage> pages) {
    }

    private final DecodoClient client;
    private final Sleeper sleeper;

    @Autowired
    public Crawler(DecodoClient client) {
        this(client, Thread::sleep);
    }

    Crawler(DecodoClient client, Sleeper sleeper) {
        this.client = client;
        this.sleeper = sleeper;
    }

    /**
     * Crawls and returns all pages.
     *
     * @param progress receives one line per notable step, for the user
     * @throws RestClientException if the API answers unexpectedly or the crawl is faulted
     */
    public Result crawl(CrawlRequest request, Consumer<String> progress) {
        CrawlJob job = client.startCrawl(request);
        if (job == null || job.crawlId() == null || job.crawlId().isBlank()) {
            throw new RestClientException("POST /crawl returned no crawl_id");
        }
        String crawlId = job.crawlId();
        progress.accept("Crawl " + crawlId + " started, waiting for it to finish...");

        CrawlStatus status = awaitCompletion(crawlId);
        if (status.isFaulted()) {
            throw new RestClientException("crawl " + crawlId + " is faulted: no page could be scraped");
        }
        progress.accept("Crawl " + crawlId + " is " + status.status()
                + (status.reason() != null ? " (" + status.reason() + ")" : "")
                + ": " + status.completed() + " pages scraped, " + status.failed() + " failed.");

        return new Result(crawlId, status.status(), readAllContent(crawlId));
    }

    private CrawlStatus awaitCompletion(String crawlId) {
        while (true) {
            CrawlStatus status = client.crawlStatus(crawlId);
            if (status == null || status.status() == null) {
                throw new RestClientException("GET /crawl/" + crawlId + "/status returned no status");
            }
            if (!status.isPending()) {
                return status;
            }
            try {
                sleeper.sleep(POLL_INTERVAL);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RestClientException("interrupted while waiting for crawl " + crawlId);
            }
        }
    }

    private List<CrawlPage> readAllContent(String crawlId) {
        List<CrawlPage> pages = new ArrayList<>();
        CrawlContent content = client.crawlContent(crawlId);
        while (content != null) {
            pages.addAll(content.pages());
            content = content.hasNext() ? client.crawlContentPage(content.next()) : null;
        }
        return pages;
    }
}
