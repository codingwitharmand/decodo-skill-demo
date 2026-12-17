package com.cwa.freshdocs.client.model;

/**
 * Body of POST /scrape.
 *
 * @param markdown whether the HTML is converted to Markdown
 * @param headless {@code html} to render JavaScript before scraping
 */
public record ScrapeRequest(String url, boolean markdown, String headless) {

    public static ScrapeRequest renderedMarkdown(String url) {
        return new ScrapeRequest(url, true, "html");
    }
}
