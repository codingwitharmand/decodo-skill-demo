package com.cwa.freshdocs.docs;

import com.cwa.freshdocs.ApiFixtures;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PageFilesTest {

    @TempDir
    Path dir;

    @Test
    void slugComesFromTheUrlPath() {
        assertThat(PageFiles.slug("https://codingwitharmand.com/en/work-with-me")).isEqualTo("en-work-with-me");
        assertThat(PageFiles.slug("https://docs.spring.io/Getting_Started.html?x=1#top")).isEqualTo("getting-started");
        assertThat(PageFiles.slug("https://decodo.com/")).isEqualTo("index");
        assertThat(PageFiles.slug("https://decodo.com")).isEqualTo("index");
        assertThat(PageFiles.slug("https://a.com/" + "x".repeat(100))).hasSize(60);
    }

    @Test
    void writesNumberedPagesWithSourceUrlOnFirstLine() throws IOException {
        String markdown = ApiFixtures.crawlContentMarkdown();

        List<Path> files = PageFiles.write(dir, List.of(
                new PageFiles.Page(ApiFixtures.HOME_URL, markdown),
                new PageFiles.Page("https://codingwitharmand.com/en/about", "# About\n")));

        assertThat(files).containsExactly(
                dir.resolve("pages/01-en.md"),
                dir.resolve("pages/02-en-about.md"));
        List<String> lines = Files.readAllLines(files.getFirst());
        assertThat(lines.getFirst()).isEqualTo("<!-- source: https://codingwitharmand.com/en -->");
        assertThat(lines.get(1)).isEmpty();
        assertThat(lines.get(2)).isEqualTo("[Skip to content](#main)");
        assertThat(Files.readString(files.getFirst())).contains("# Engineer. Creator. Teacher. Builder.");
    }

    @Test
    void replacesPageFilesOfAnEarlierRun() throws IOException {
        Path pages = Files.createDirectories(dir.resolve("pages"));
        Files.writeString(pages.resolve("07-stale.md"), "old");
        Files.writeString(pages.resolve("notes.txt"), "kept");

        PageFiles.write(dir, List.of(new PageFiles.Page(ApiFixtures.HOME_URL, "# Home")));

        try (var files = Files.list(pages)) {
            assertThat(files.map(file -> file.getFileName().toString()).sorted())
                    .containsExactly("01-en.md", "notes.txt");
        }
    }

    @Test
    void readsBackSourceUrlAndBody() {
        PageFiles.write(dir, List.of(new PageFiles.Page(ApiFixtures.HOME_URL, ApiFixtures.crawlContentMarkdown())));

        assertThat(PageFiles.read(dir)).singleElement().satisfies(page -> {
            assertThat(page.file()).isEqualTo(Path.of("pages", "01-en.md"));
            assertThat(page.sourceUrl()).isEqualTo(ApiFixtures.HOME_URL);
            assertThat(page.body()).isEqualTo(ApiFixtures.crawlContentMarkdown().strip());
        });
    }

    @Test
    void titleIsTheFirstLevelOneHeading() {
        // The sample has "## Menu" before its only H1.
        assertThat(PageFiles.title(ApiFixtures.crawlContentMarkdown())).contains("Engineer. Creator. Teacher. Builder.");
        assertThat(PageFiles.title(ApiFixtures.scrapeMarkdown())).contains("Engineer. Creator. Teacher. Builder.");
        assertThat(PageFiles.title("```\n# not a title\n```\n## Setup\n")).contains("Setup");
        assertThat(PageFiles.title("#hashtag\nplain text")).isEmpty();
    }
}
