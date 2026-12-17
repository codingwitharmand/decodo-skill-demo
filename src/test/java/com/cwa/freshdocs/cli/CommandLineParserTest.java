package com.cwa.freshdocs.cli;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CommandLineParserTest {

    @Test
    void searchUsesDefaultLimit() {
        assertThat(CommandLineParser.parse("search", "spring boot 4"))
                .isEqualTo(new Command.Search("spring boot 4", 5));
    }

    @Test
    void searchAcceptsLimitOptionInAnyPosition() {
        assertThat(CommandLineParser.parse("search", "--limit=3", "spring boot"))
                .isEqualTo(new Command.Search("spring boot", 3));
        assertThat(CommandLineParser.parse("search", "spring boot", "--limit=10"))
                .isEqualTo(new Command.Search("spring boot", 10));
    }

    @Test
    void searchJoinsUnquotedWords() {
        assertThat(CommandLineParser.parse("search", "spring", "boot"))
                .isEqualTo(new Command.Search("spring boot", 5));
    }

    @Test
    void searchRejectsInvalidLimit() {
        assertThatThrownBy(() -> CommandLineParser.parse("search", "q", "--limit=abc"))
                .isInstanceOf(UsageException.class).hasMessageContaining("whole number");
        assertThatThrownBy(() -> CommandLineParser.parse("search", "q", "--limit=0"))
                .isInstanceOf(UsageException.class).hasMessageContaining("at least 1");
    }

    @Test
    void searchRequiresQuery() {
        assertThatThrownBy(() -> CommandLineParser.parse("search"))
                .isInstanceOf(UsageException.class).hasMessageContaining("needs a query");
        assertThatThrownBy(() -> CommandLineParser.parse("search", "  "))
                .isInstanceOf(UsageException.class).hasMessageContaining("needs a query");
    }

    @Test
    void mapTakesOneUrl() {
        assertThat(CommandLineParser.parse("map", "https://decodo.com"))
                .isEqualTo(new Command.Map("https://decodo.com"));
    }

    @Test
    void mapRejectsMissingOrExtraUrl() {
        assertThatThrownBy(() -> CommandLineParser.parse("map"))
                .isInstanceOf(UsageException.class).hasMessageContaining("needs a URL");
        assertThatThrownBy(() -> CommandLineParser.parse("map", "https://a.com", "https://b.com"))
                .isInstanceOf(UsageException.class).hasMessageContaining("single URL");
    }

    @Test
    void crawlParsesSelectLimitAndOut() {
        assertThat(CommandLineParser.parse("crawl", "https://docs.spring.io",
                "--select=^/spring-boot/reference, ^/spring-boot/how-to", "--limit=15", "--out=docs/spring"))
                .isEqualTo(new Command.Crawl("https://docs.spring.io",
                        List.of("^/spring-boot/reference", "^/spring-boot/how-to"), 15, Path.of("docs/spring")));
    }

    @Test
    void crawlDefaultsToFifteenPagesAndEveryPath() {
        assertThat(CommandLineParser.parse("crawl", "https://docs.spring.io", "--out=out"))
                .isEqualTo(new Command.Crawl("https://docs.spring.io", List.of(), 15, Path.of("out")));
    }

    @Test
    void crawlRequiresUrlOutAndValidOptions() {
        assertThatThrownBy(() -> CommandLineParser.parse("crawl", "--out=out"))
                .isInstanceOf(UsageException.class).hasMessageContaining("crawl needs a URL");
        assertThatThrownBy(() -> CommandLineParser.parse("crawl", "https://a.com"))
                .isInstanceOf(UsageException.class).hasMessageContaining("needs --out=<dir>");
        assertThatThrownBy(() -> CommandLineParser.parse("crawl", "https://a.com", "--out=o", "--select=,"))
                .isInstanceOf(UsageException.class).hasMessageContaining("at least one path pattern");
        assertThatThrownBy(() -> CommandLineParser.parse("crawl", "https://a.com", "--out=o", "--limit=0"))
                .isInstanceOf(UsageException.class).hasMessageContaining("at least 1");
    }

    @Test
    void scrapeParsesUrlAndOut() {
        assertThat(CommandLineParser.parse("scrape", "https://decodo.com", "--out=page.md"))
                .isEqualTo(new Command.Scrape("https://decodo.com", Path.of("page.md")));
        assertThatThrownBy(() -> CommandLineParser.parse("scrape", "https://decodo.com"))
                .isInstanceOf(UsageException.class).hasMessageContaining("needs --out=<file>");
        assertThatThrownBy(() -> CommandLineParser.parse("scrape", "https://decodo.com", "--out=a", "--limit=2"))
                .isInstanceOf(UsageException.class).hasMessageContaining("Unknown option '--limit' for scrape");
    }

    @Test
    void packParsesFolderAndName() {
        assertThat(CommandLineParser.parse("pack", "docs/spring", "--name=Spring Boot 4"))
                .isEqualTo(new Command.Pack(Path.of("docs/spring"), "Spring Boot 4"));
        assertThat(CommandLineParser.parse("pack", "docs/spring"))
                .isEqualTo(new Command.Pack(Path.of("docs/spring"), "spring"));
        assertThatThrownBy(() -> CommandLineParser.parse("pack"))
                .isInstanceOf(UsageException.class).hasMessageContaining("pack needs a folder");
        assertThatThrownBy(() -> CommandLineParser.parse("pack", "a", "b"))
                .isInstanceOf(UsageException.class).hasMessageContaining("single folder");
    }

    @Test
    void rejectsUnknownOption() {
        assertThatThrownBy(() -> CommandLineParser.parse("map", "https://decodo.com", "--limit=3"))
                .isInstanceOf(UsageException.class).hasMessageContaining("Unknown option '--limit' for map");
    }

    @Test
    void rejectsOptionWithoutValue() {
        assertThatThrownBy(() -> CommandLineParser.parse("search", "q", "--limit"))
                .isInstanceOf(UsageException.class).hasMessageContaining("--option=value");
    }

    @Test
    void rejectsUnknownOrMissingCommand() {
        assertThatThrownBy(() -> CommandLineParser.parse("deploy", "https://decodo.com"))
                .isInstanceOf(UsageException.class).hasMessageContaining("Unknown command 'deploy'");
        assertThatThrownBy(CommandLineParser::parse)
                .isInstanceOf(UsageException.class).hasMessageContaining("Missing command");
    }

    @Test
    void recognizesHelp() {
        assertThat(CommandLineParser.parse("help")).isEqualTo(Command.Help.overview());
        assertThat(CommandLineParser.parse("--help")).isEqualTo(Command.Help.overview());
        assertThat(CommandLineParser.parse("-h")).isEqualTo(Command.Help.overview());
        assertThat(CommandLineParser.parse("help", "help")).isEqualTo(Command.Help.overview());
    }

    @Test
    void recognizesHelpForOneCommand() {
        assertThat(CommandLineParser.parse("help", "crawl")).isEqualTo(new Command.Help("crawl"));
        assertThat(CommandLineParser.parse("crawl", "--help")).isEqualTo(new Command.Help("crawl"));
        assertThat(CommandLineParser.parse("--help", "scrape")).isEqualTo(new Command.Help("scrape"));
        assertThat(CommandLineParser.parse("pack", "-h")).isEqualTo(new Command.Help("pack"));
    }

    @Test
    void helpFlagWinsOverInvalidArguments() {
        assertThat(CommandLineParser.parse("crawl", "--limit", "--help")).isEqualTo(new Command.Help("crawl"));
        assertThat(CommandLineParser.parse("search", "--limit=abc", "--help")).isEqualTo(new Command.Help("search"));
    }

    @Test
    void helpRejectsUnknownCommand() {
        assertThatThrownBy(() -> CommandLineParser.parse("help", "deploy"))
                .isInstanceOf(UsageException.class).hasMessageContaining("Unknown command 'deploy', expected one of");
        assertThatThrownBy(() -> CommandLineParser.parse("deploy", "--help"))
                .isInstanceOf(UsageException.class).hasMessageContaining("Unknown command 'deploy'");
        assertThatThrownBy(() -> CommandLineParser.parse("help", "crawl", "map"))
                .isInstanceOf(UsageException.class).hasMessageContaining("single command");
    }

    @Test
    void usageErrorsNameTheirCommand() {
        assertThatThrownBy(() -> CommandLineParser.parse("crawl", "https://a.com"))
                .isInstanceOfSatisfying(UsageException.class, e -> assertThat(e.command()).isEqualTo("crawl"));
        assertThatThrownBy(() -> CommandLineParser.parse("search", "q", "--limit"))
                .isInstanceOfSatisfying(UsageException.class, e -> assertThat(e.command()).isEqualTo("search"));
        assertThatThrownBy(() -> CommandLineParser.parse("deploy"))
                .isInstanceOfSatisfying(UsageException.class, e -> assertThat(e.command()).isNull());
    }
}
