package com.cwa.freshdocs.docs;

import com.cwa.freshdocs.ApiFixtures;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LlmsPackerTest {

    private static final LocalDate DATE = LocalDate.of(2026, 12, 9);

    @TempDir
    Path dir;

    @Test
    void writesIndexWithOneLinePerPage() throws IOException {
        writeSamplePages();

        LlmsPacker.Result result = LlmsPacker.pack(dir, "Coding With Armand", DATE);

        assertThat(result.pageCount()).isEqualTo(2);
        assertThat(result.changelog()).isEmpty();
        assertThat(Files.readString(result.index())).isEqualTo("""
                # Coding With Armand

                > Documentation snapshot of Coding With Armand, generated on 2026-12-09, 2 pages.

                ## Pages

                - [Engineer. Creator. Teacher. Builder.](pages/01-en.md): https://codingwitharmand.com/en
                - [02-en-contact](pages/02-en-contact.md): https://codingwitharmand.com/en/contact
                """);
    }

    @Test
    void appendsChangelogWhenPresent() throws IOException {
        writeSamplePages();
        Files.writeString(dir.resolve("CHANGELOG.md"), "# Changelog\n\n## 4.2.0\n\n- New crawl command.\n");

        LlmsPacker.Result result = LlmsPacker.pack(dir, "Docs", DATE);

        assertThat(result.changelog()).contains(dir.resolve("CHANGELOG.md"));
        assertThat(Files.readString(result.index())).endsWith("""
                - [02-en-contact](pages/02-en-contact.md): https://codingwitharmand.com/en/contact

                ## Changelog

                ## 4.2.0

                - New crawl command.
                """);
        assertThat(Files.readString(result.full())).endsWith("## Changelog\n\n## 4.2.0\n\n- New crawl command.\n");
    }

    @Test
    void fullFileConcatenatesAllContent() throws IOException {
        writeSamplePages();

        String full = Files.readString(LlmsPacker.pack(dir, "Docs", DATE).full());

        assertThat(full).startsWith("# Docs\n\n> Full documentation snapshot of Docs, generated on 2026-12-09.\n");
        assertThat(full).contains(ApiFixtures.crawlContentMarkdown().strip());
        assertThat(full).contains("<!-- source: https://codingwitharmand.com/en -->\n\n[Skip to content](#main)");
        assertThat(full).endsWith("<!-- source: https://codingwitharmand.com/en/contact -->\n\nWrite to me.\n");
        assertThat(full.indexOf("Engineer. Creator.")).isLessThan(full.indexOf("Write to me."));
    }

    @Test
    void packsAnEmptyFolder() throws IOException {
        LlmsPacker.Result result = LlmsPacker.pack(dir, "Empty", DATE);

        assertThat(result.pageCount()).isZero();
        assertThat(Files.readString(result.index())).contains("0 pages", "## Pages");
    }

    private void writeSamplePages() {
        PageFiles.write(dir, List.of(
                new PageFiles.Page(ApiFixtures.HOME_URL, ApiFixtures.crawlContentMarkdown()),
                new PageFiles.Page("https://codingwitharmand.com/en/contact", "Write to me.")));
    }
}
