package com.cwa.freshdocs.cli;

import com.cwa.freshdocs.ApiFixtures;
import com.cwa.freshdocs.client.Crawler;
import com.cwa.freshdocs.client.DecodoClient;
import com.cwa.freshdocs.config.DecodoProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static com.cwa.freshdocs.ApiFixtures.BASE_URL;
import static com.cwa.freshdocs.ApiFixtures.CRAWL_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class FreshDocsRunnerTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-09T10:00:00Z"), ZoneOffset.UTC);

    @TempDir
    Path dir;

    private final RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final ByteArrayOutputStream err = new ByteArrayOutputStream();

    @Test
    void scrapeWritesRenderedMarkdownToFile() throws IOException {
        server.expect(requestTo(BASE_URL + "/scrape"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {"url": "https://codingwitharmand.com/en", "markdown": true, "headless": "html"}
                        """, true))
                .andRespond(withSuccess(ApiFixtures.scrapeResponse(), MediaType.APPLICATION_JSON));
        Path file = dir.resolve("nested/home.md");

        int exitCode = run("test-key", "scrape", ApiFixtures.HOME_URL, "--out=" + file);

        server.verify();
        assertThat(exitCode).isZero();
        assertThat(Files.readString(file)).isEqualTo(ApiFixtures.scrapeMarkdown());
        assertThat(out.toString(StandardCharsets.UTF_8)).contains(file.toString());
    }

    @Test
    void scrapeReportsApiErrorsWithExitCode2() {
        server.expect(requestTo(BASE_URL + "/scrape")).andRespond(withServerError());
        Path file = dir.resolve("home.md");

        int exitCode = run("test-key", "scrape", ApiFixtures.HOME_URL, "--out=" + file);

        assertThat(exitCode).isEqualTo(2);
        assertThat(file).doesNotExist();
        assertThat(err.toString(StandardCharsets.UTF_8)).contains("HTTP 500");
    }

    @Test
    void crawlWritesOnePageFilePerScrapedPage() throws IOException {
        server.expect(requestTo(BASE_URL + "/crawl"))
                .andExpect(content().json("""
                        {
                          "url": "https://codingwitharmand.com/en",
                          "limit": 15,
                          "select_paths": ["^/en/about", "^/en/learn"],
                          "JS_retry": true,
                          "output": "markdown"
                        }
                        """, true))
                .andRespond(withSuccess(ApiFixtures.crawlStarted(), MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/crawl/" + CRAWL_ID + "/status"))
                .andRespond(withSuccess(ApiFixtures.crawlStatus("done"), MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/crawl/" + CRAWL_ID + "?type=content"))
                .andRespond(withSuccess(ApiFixtures.crawlContentFirstPage(), MediaType.APPLICATION_JSON));
        server.expect(requestTo(ApiFixtures.crawlContentNextUrl()))
                .andRespond(withSuccess(ApiFixtures.crawlContentLastPage(), MediaType.APPLICATION_JSON));

        int exitCode = run("test-key", "crawl", ApiFixtures.HOME_URL,
                "--select=^/en/about,^/en/learn", "--limit=15", "--out=" + dir);

        server.verify();
        assertThat(exitCode).isZero();
        Path home = dir.resolve("pages/01-en.md");
        Path about = dir.resolve("pages/02-en-about.md");
        assertThat(Files.readString(home)).startsWith("<!-- source: https://codingwitharmand.com/en -->\n\n")
                .contains(ApiFixtures.crawlContentMarkdown().strip());
        assertThat(Files.readString(about))
                .isEqualTo("<!-- source: https://codingwitharmand.com/en/about -->\n\n# About\n\nBackend engineer first.\n");
        assertThat(dir.resolve("pages/03-en-learn.md")).doesNotExist();
        assertThat(err.toString(StandardCharsets.UTF_8))
                .contains("Skipped https://codingwitharmand.com/en/learn: timeout.", "Wrote 2 pages");
    }

    @Test
    void packNeedsNoApiKey() throws IOException {
        Files.createDirectories(dir.resolve("pages"));
        Files.writeString(dir.resolve("pages/01-en.md"),
                "<!-- source: https://codingwitharmand.com/en -->\n\n" + ApiFixtures.crawlContentMarkdown());

        int exitCode = run("", "pack", dir.toString(), "--name=Coding With Armand");

        assertThat(exitCode).isZero();
        assertThat(Files.readString(dir.resolve("llms.txt")))
                .startsWith("# Coding With Armand\n")
                .contains("2026-12-09")
                .contains("- [Engineer. Creator. Teacher. Builder.](pages/01-en.md): https://codingwitharmand.com/en");
        assertThat(Files.readString(dir.resolve("llms-full.txt"))).contains("## Recent videos");
    }

    @Test
    void packRejectsMissingFolder() {
        int exitCode = run("", "pack", dir.resolve("missing").toString());

        assertThat(exitCode).isEqualTo(1);
        assertThat(err.toString(StandardCharsets.UTF_8)).contains("not one");
    }

    @Test
    void crawlNeedsApiKey() {
        int exitCode = run("", "crawl", ApiFixtures.HOME_URL, "--out=" + dir);

        assertThat(exitCode).isEqualTo(1);
        assertThat(err.toString(StandardCharsets.UTF_8)).contains("DECODO_API_KEY");
    }

    @Test
    void helpListsEveryCommandWithoutApiKey() {
        int exitCode = run("", "help");

        assertThat(exitCode).isZero();
        assertThat(out.toString(StandardCharsets.UTF_8))
                .contains("Usage: fresh-docs <command>", "search", "map", "crawl", "scrape", "pack",
                        "fresh-docs help <command>", "DECODO_API_KEY", "Exit codes");
        assertThat(err.toString(StandardCharsets.UTF_8)).isEmpty();
    }

    @Test
    void commandHelpShowsItsOptionsAndDefaults() {
        int exitCode = run("", "crawl", "--help");

        assertThat(exitCode).isZero();
        assertThat(out.toString(StandardCharsets.UTF_8))
                .startsWith("Usage: fresh-docs crawl <url> --out=<dir>")
                .contains("--select=<regexes>", "--limit=<n>", "(default: 15)", "Example:");
    }

    @Test
    void everyCommandHasHelp() {
        for (String command : HelpText.commands()) {
            assertThat(HelpText.forCommand(command)).startsWith("Usage: fresh-docs " + command);
        }
    }

    @Test
    void usageErrorShowsTheCommandSynopsis() {
        int exitCode = run("test-key", "scrape", ApiFixtures.HOME_URL);

        assertThat(exitCode).isEqualTo(1);
        assertThat(out.toString(StandardCharsets.UTF_8)).isEmpty();
        assertThat(err.toString(StandardCharsets.UTF_8))
                .contains("Error: scrape needs --out=<file>.", "Usage: fresh-docs scrape <url> --out=<file>",
                        "Run 'fresh-docs help scrape' for details.")
                .doesNotContain("Commands:");
    }

    @Test
    void unknownCommandShowsTheCommandList() {
        int exitCode = run("test-key", "deploy");

        assertThat(exitCode).isEqualTo(1);
        assertThat(err.toString(StandardCharsets.UTF_8)).contains("Unknown command 'deploy'", "Commands:");
    }

    private int run(String apiKey, String... args) {
        var properties = new DecodoProperties(BASE_URL, apiKey);
        var client = new DecodoClient(builder.build(), properties);
        var runner = new FreshDocsRunner(client, new Crawler(client), properties, CLOCK,
                new PrintStream(out, true, StandardCharsets.UTF_8), new PrintStream(err, true, StandardCharsets.UTF_8));
        runner.run(args);
        return runner.getExitCode();
    }
}
