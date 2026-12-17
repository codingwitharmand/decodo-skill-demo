package com.cwa.freshdocs;

import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * API responses built around the page content in {@code samples/}. The samples hold the Markdown of real pages; the
 * JSON around it follows the response shapes documented for the Decodo Web Data API.
 */
public final class ApiFixtures {

    public static final String BASE_URL = "https://data.decodo.com/v1";
    public static final String CRAWL_ID = "3b9ed512-74a8-4470-a76b-2494a12a70ed";
    public static final String HOME_URL = "https://codingwitharmand.com/en";

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private ApiFixtures() {
    }

    public static String crawlContentMarkdown() {
        return read("samples/crawl-content.md");
    }

    public static String scrapeMarkdown() {
        return read("samples/scrape.md");
    }

    public static String crawlStarted() {
        return """
                {
                  "target": "crawl",
                  "url": "%s",
                  "created_at": "2026-12-09 10:00:00",
                  "crawl_id": "%s",
                  "status": "pending",
                  "crawl_status": "%s/crawl/%s/status",
                  "results_tasks": "%s/crawl/%s",
                  "results_content": "%s/crawl/%s?type=content"
                }
                """.formatted(HOME_URL, CRAWL_ID, BASE_URL, CRAWL_ID, BASE_URL, CRAWL_ID, BASE_URL, CRAWL_ID);
    }

    public static String crawlStatus(String status) {
        return """
                {
                  "target": "crawl",
                  "url": "%s",
                  "crawl_id": "%s",
                  "status": "%s",
                  "output": "markdown",
                  "discovered": 3,
                  "completed": 2,
                  "failed": 1,
                  "in_flight": 0
                }
                """.formatted(HOME_URL, CRAWL_ID, status);
    }

    /**
     * The first page of crawl content: the home page from samples/crawl-content.md, a link to the next page.
     */
    public static String crawlContentFirstPage() {
        return """
                {
                  "crawl_id": "%s",
                  "url": [
                    {
                      "task_id": "7513859416597222401",
                      "status": "done",
                      "created_at": "2026-12-09 10:00:01",
                      "updated_at": "2026-12-09 10:00:06",
                      "url": "%s",
                      "depth": 0,
                      "content": %s
                    }
                  ],
                  "next": "%s",
                  "total": 3
                }
                """.formatted(CRAWL_ID, HOME_URL, json(crawlContentMarkdown()), crawlContentNextUrl());
    }

    public static String crawlContentNextUrl() {
        return BASE_URL + "/crawl/" + CRAWL_ID + "?cursor=c2&type=content";
    }

    /**
     * The last page of crawl content: one scraped page and one faulted page, no next link.
     */
    public static String crawlContentLastPage() {
        return """
                {
                  "crawl_id": "%s",
                  "url": [
                    {
                      "task_id": "7513859416597222402",
                      "status": "done",
                      "url": "https://codingwitharmand.com/en/about",
                      "parent_url": "%s",
                      "depth": 1,
                      "content": "# About\\n\\nBackend engineer first."
                    },
                    {
                      "task_id": "7513859416597222403",
                      "status": "faulted",
                      "url": "https://codingwitharmand.com/en/learn",
                      "parent_url": "%s",
                      "depth": 1,
                      "content_error": "timeout"
                    }
                  ],
                  "total": 3
                }
                """.formatted(CRAWL_ID, HOME_URL, HOME_URL);
    }

    /**
     * A scrape response whose content is samples/scrape.md.
     */
    public static String scrapeResponse() {
        return """
                {
                  "results": [
                    {
                      "content": %s,
                      "headers": {"content-type": "text/html; charset=utf-8"},
                      "cookies": [],
                      "status_code": 200,
                      "task_id": "7422278918918391809",
                      "created_at": "2026-12-09 10:00:00",
                      "updated_at": "2026-12-09 10:00:04"
                    }
                  ]
                }
                """.formatted(json(scrapeMarkdown()));
    }

    private static String json(String text) {
        return MAPPER.writeValueAsString(text);
    }

    private static String read(String path) {
        try {
            return Files.readString(Path.of(path));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
