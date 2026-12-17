package com.cwa.freshdocs.cli;

import com.cwa.freshdocs.client.Crawler;
import com.cwa.freshdocs.client.DecodoClient;
import com.cwa.freshdocs.client.model.CrawlRequest;
import com.cwa.freshdocs.client.model.OrganicResult;
import com.cwa.freshdocs.client.model.ScrapeResult;
import com.cwa.freshdocs.config.DecodoProperties;
import com.cwa.freshdocs.docs.LlmsPacker;
import com.cwa.freshdocs.docs.PageFiles;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.ExitCodeGenerator;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Entry point of the CLI: parses the arguments, calls the API and prints the result.
 */
@Component
public class FreshDocsRunner implements CommandLineRunner, ExitCodeGenerator {

    static final int OK = 0;
    static final int USAGE_ERROR = 1;
    static final int API_ERROR = 2;

    private static final int MAX_ERROR_BODY = 300;

    private final DecodoClient client;
    private final Crawler crawler;
    private final DecodoProperties properties;
    private final Clock clock;
    private final PrintStream out;
    private final PrintStream err;
    private int exitCode = OK;

    @Autowired
    public FreshDocsRunner(DecodoClient client, Crawler crawler, DecodoProperties properties) {
        this(client, crawler, properties, Clock.systemDefaultZone(), System.out, System.err);
    }

    FreshDocsRunner(DecodoClient client, Crawler crawler, DecodoProperties properties, Clock clock,
                    PrintStream out, PrintStream err) {
        this.client = client;
        this.crawler = crawler;
        this.properties = properties;
        this.clock = clock;
        this.out = out;
        this.err = err;
    }

    @Override
    public void run(String... args) {
        try {
            Command command = CommandLineParser.parse(args);
            if (needsApiKey(command) && !properties.hasApiKey()) {
                err.println("Error: the DECODO_API_KEY environment variable is not set.");
                exitCode = USAGE_ERROR;
                return;
            }
            switch (command) {
                case Command.Search search -> printSearch(search);
                case Command.Map map -> printMap(map);
                case Command.Crawl crawl -> crawl(crawl);
                case Command.Scrape scrape -> scrape(scrape);
                case Command.Pack pack -> pack(pack);
                case Command.Help help -> out.print(help.command() == null
                        ? HelpText.overview()
                        : HelpText.forCommand(help.command()));
            }
        } catch (UsageException e) {
            err.println("Error: " + e.getMessage());
            err.println();
            if (e.command() != null) {
                err.println(HelpText.usageLine(e.command()));
                err.println("Run 'fresh-docs help " + e.command() + "' for details.");
            } else {
                err.print(HelpText.overview());
            }
            exitCode = USAGE_ERROR;
        } catch (UncheckedIOException e) {
            err.println("Error: file system error (" + e.getCause().getMessage() + ").");
            exitCode = USAGE_ERROR;
        } catch (RestClientResponseException e) {
            err.println("Error: Decodo API returned HTTP " + e.getStatusCode().value() + "." + bodySnippet(e));
            exitCode = API_ERROR;
        } catch (ResourceAccessException e) {
            err.println("Error: could not reach the Decodo API (" + e.getMostSpecificCause().getMessage() + ").");
            exitCode = API_ERROR;
        } catch (RestClientException e) {
            err.println("Error: unexpected response from the Decodo API (" + e.getMessage() + ").");
            exitCode = API_ERROR;
        }
    }

    private void printSearch(Command.Search search) {
        var response = client.search(search.query(), search.limit());
        if (response == null || response.organic().isEmpty()) {
            err.println("No results.");
            return;
        }
        for (OrganicResult result : response.organic()) {
            out.println(result.rank() + ". " + result.title());
            out.println("   " + result.link());
        }
    }

    private void printMap(Command.Map map) {
        var response = client.map(map.url());
        if (response == null || response.urls().isEmpty()) {
            err.println("No URLs found.");
            return;
        }
        response.urls().forEach(out::println);
    }

    private void crawl(Command.Crawl crawl) {
        var request = CrawlRequest.markdown(crawl.url(), crawl.limit(), crawl.selectPaths());
        Crawler.Result result = crawler.crawl(request, err::println);
        if (!"done".equals(result.status())) {
            err.println("Warning: crawl ended with status '" + result.status() + "', the pages may be incomplete.");
        }

        List<PageFiles.Page> pages = result.pages().stream()
                .filter(page -> {
                    if (!page.hasContent()) {
                        err.println("Skipped " + page.url() + ": "
                                + (page.contentError() != null ? page.contentError() : "no content") + ".");
                    }
                    return page.hasContent();
                })
                .map(page -> new PageFiles.Page(page.url(), page.content()))
                .toList();
        if (pages.isEmpty()) {
            err.println("No pages with content.");
            return;
        }
        List<Path> files = PageFiles.write(crawl.out(), pages);
        files.forEach(out::println);
        err.println("Wrote " + files.size() + " pages to " + crawl.out().resolve(PageFiles.PAGES_DIR) + ".");
    }

    private void scrape(Command.Scrape scrape) {
        var response = client.scrape(scrape.url());
        if (response == null || response.results().isEmpty() || response.results().getFirst().content() == null) {
            throw new RestClientException("POST /scrape returned no content");
        }
        ScrapeResult result = response.results().getFirst();
        if (result.statusCode() >= 400) {
            throw new RestClientException("the target site answered HTTP " + result.statusCode());
        }
        try {
            Path parent = scrape.out().toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(scrape.out(), result.content(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        out.println(scrape.out());
    }

    private void pack(Command.Pack pack) {
        if (!Files.isDirectory(pack.dir())) {
            throw new UsageException("pack needs an existing folder, '" + pack.dir() + "' is not one.", "pack");
        }
        var result = LlmsPacker.pack(pack.dir(), pack.name(), LocalDate.now(clock));
        if (result.pageCount() == 0) {
            err.println("Warning: no page files in " + pack.dir().resolve(PageFiles.PAGES_DIR) + ".");
        }
        out.println(result.index());
        out.println(result.full());
        err.println("Packed " + result.pageCount() + (result.pageCount() == 1 ? " page" : " pages")
                + result.changelog().map(file -> " and " + file.getFileName()).orElse("") + ".");
    }

    private static boolean needsApiKey(Command command) {
        return !(command instanceof Command.Help || command instanceof Command.Pack);
    }

    private static String bodySnippet(RestClientResponseException e) {
        String body = e.getResponseBodyAsString().strip();
        if (body.isEmpty()) {
            return "";
        }
        if (body.length() > MAX_ERROR_BODY) {
            body = body.substring(0, MAX_ERROR_BODY) + "...";
        }
        return " " + body;
    }

    @Override
    public int getExitCode() {
        return exitCode;
    }
}
