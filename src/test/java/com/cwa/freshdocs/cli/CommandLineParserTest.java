package com.cwa.freshdocs.cli;

import org.junit.jupiter.api.Test;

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
        assertThatThrownBy(() -> CommandLineParser.parse("crawl", "https://decodo.com"))
                .isInstanceOf(UsageException.class).hasMessageContaining("Unknown command 'crawl'");
        assertThatThrownBy(CommandLineParser::parse)
                .isInstanceOf(UsageException.class).hasMessageContaining("Missing command");
    }

    @Test
    void recognizesHelp() {
        assertThat(CommandLineParser.parse("help")).isInstanceOf(Command.Help.class);
        assertThat(CommandLineParser.parse("--help")).isInstanceOf(Command.Help.class);
    }
}
