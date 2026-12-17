package com.cwa.freshdocs.client;

import com.cwa.freshdocs.client.model.CrawlPage;
import com.cwa.freshdocs.client.model.CrawlRequest;
import com.cwa.freshdocs.config.DecodoProperties;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static com.cwa.freshdocs.ApiFixtures.BASE_URL;
import static com.cwa.freshdocs.ApiFixtures.CRAWL_ID;
import static com.cwa.freshdocs.ApiFixtures.HOME_URL;
import static com.cwa.freshdocs.ApiFixtures.crawlContentFirstPage;
import static com.cwa.freshdocs.ApiFixtures.crawlContentLastPage;
import static com.cwa.freshdocs.ApiFixtures.crawlContentMarkdown;
import static com.cwa.freshdocs.ApiFixtures.crawlContentNextUrl;
import static com.cwa.freshdocs.ApiFixtures.crawlStarted;
import static com.cwa.freshdocs.ApiFixtures.crawlStatus;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class CrawlerTest {

    private final RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final DecodoClient client = new DecodoClient(builder.build(), new DecodoProperties(BASE_URL, "test-key"));
    private final List<Duration> sleeps = new ArrayList<>();
    private final Crawler crawler = new Crawler(client, sleeps::add);
    private final List<String> progress = new ArrayList<>();

    @Test
    void startsCrawlWithMarkdownJsRetryAndSelectedPaths() {
        server.expect(requestTo(BASE_URL + "/crawl"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {
                          "url": "https://codingwitharmand.com/en",
                          "limit": 15,
                          "select_paths": ["^/en/about", "^/en/learn"],
                          "JS_retry": true,
                          "output": "markdown"
                        }
                        """, true))
                .andRespond(json(crawlStarted()));
        expectStatus("done");
        expectContent();

        crawler.crawl(CrawlRequest.markdown(HOME_URL, 15, List.of("^/en/about", "^/en/learn")), progress::add);

        server.verify();
    }

    @Test
    void omitsSelectPathsWhenNoneGiven() {
        server.expect(requestTo(BASE_URL + "/crawl"))
                .andExpect(content().json("""
                        {"url": "https://codingwitharmand.com/en", "limit": 3, "JS_retry": true, "output": "markdown"}
                        """, true))
                .andRespond(json(crawlStarted()));
        expectStatus("done");
        expectContent();

        crawler.crawl(CrawlRequest.markdown(HOME_URL, 3, List.of()), progress::add);

        server.verify();
    }

    @Test
    void pollsEveryFiveSecondsWhilePendingThenReadsEveryContentPage() {
        server.expect(requestTo(BASE_URL + "/crawl")).andRespond(json(crawlStarted()));
        expectStatus("pending");
        expectStatus("pending");
        expectStatus("done");
        expectContent();

        Crawler.Result result = crawler.crawl(CrawlRequest.markdown(HOME_URL, 15, List.of()), progress::add);

        server.verify();
        assertThat(sleeps).containsExactly(Duration.ofSeconds(5), Duration.ofSeconds(5));
        assertThat(result.crawlId()).isEqualTo(CRAWL_ID);
        assertThat(result.status()).isEqualTo("done");
        assertThat(result.pages()).extracting(CrawlPage::url).containsExactly(
                HOME_URL, "https://codingwitharmand.com/en/about", "https://codingwitharmand.com/en/learn");
        assertThat(result.pages().getFirst().content()).isEqualTo(crawlContentMarkdown());
        assertThat(result.pages().get(2).hasContent()).isFalse();
        assertThat(result.pages().get(2).contentError()).isEqualTo("timeout");
        assertThat(progress).last().asString().contains("done", "2 pages scraped", "1 failed");
    }

    @Test
    void readsContentOfTruncatedCrawl() {
        server.expect(requestTo(BASE_URL + "/crawl")).andRespond(json(crawlStarted()));
        expectStatus("truncated");
        expectContent();

        Crawler.Result result = crawler.crawl(CrawlRequest.markdown(HOME_URL, 15, List.of()), progress::add);

        assertThat(result.status()).isEqualTo("truncated");
        assertThat(result.pages()).hasSize(3);
    }

    @Test
    void failsWhenCrawlIsFaulted() {
        server.expect(requestTo(BASE_URL + "/crawl")).andRespond(json(crawlStarted()));
        expectStatus("faulted");

        assertThatThrownBy(() -> crawler.crawl(CrawlRequest.markdown(HOME_URL, 15, List.of()), progress::add))
                .isInstanceOf(RestClientException.class).hasMessageContaining("faulted");
        server.verify();
    }

    @Test
    void refusesNextLinkOutsideTheApi() {
        server.expect(requestTo(BASE_URL + "/crawl")).andRespond(json(crawlStarted()));
        expectStatus("done");
        server.expect(requestTo(BASE_URL + "/crawl/" + CRAWL_ID + "?type=content"))
                .andRespond(json(crawlContentFirstPage().replace(crawlContentNextUrl(), "https://evil.example/steal")));

        assertThatThrownBy(() -> crawler.crawl(CrawlRequest.markdown(HOME_URL, 15, List.of()), progress::add))
                .isInstanceOf(RestClientException.class).hasMessageContaining("outside the Decodo API");
    }

    private void expectStatus(String status) {
        server.expect(requestTo(BASE_URL + "/crawl/" + CRAWL_ID + "/status"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(json(crawlStatus(status)));
    }

    private void expectContent() {
        server.expect(requestTo(BASE_URL + "/crawl/" + CRAWL_ID + "?type=content"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(json(crawlContentFirstPage()));
        server.expect(requestTo(crawlContentNextUrl()))
                .andExpect(method(HttpMethod.GET))
                .andRespond(json(crawlContentLastPage()));
    }

    private static org.springframework.test.web.client.ResponseCreator json(String body) {
        return withSuccess(body, MediaType.APPLICATION_JSON);
    }
}
