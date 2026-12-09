package com.cwa.freshdocs.cli;

import com.cwa.freshdocs.client.DecodoClient;
import com.cwa.freshdocs.client.model.OrganicResult;
import com.cwa.freshdocs.config.DecodoProperties;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.ExitCodeGenerator;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.io.PrintStream;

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
    private final DecodoProperties properties;
    private final PrintStream out = System.out;
    private final PrintStream err = System.err;
    private int exitCode = OK;

    public FreshDocsRunner(DecodoClient client, DecodoProperties properties) {
        this.client = client;
        this.properties = properties;
    }

    @Override
    public void run(String... args) {
        try {
            Command command = CommandLineParser.parse(args);
            if (!(command instanceof Command.Help) && !properties.hasApiKey()) {
                err.println("Error: the DECODO_API_KEY environment variable is not set.");
                exitCode = USAGE_ERROR;
                return;
            }
            switch (command) {
                case Command.Search search -> printSearch(search);
                case Command.Map map -> printMap(map);
                case Command.Help help -> out.print(CommandLineParser.USAGE);
            }
        } catch (UsageException e) {
            err.println("Error: " + e.getMessage());
            err.println();
            err.print(CommandLineParser.USAGE);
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
