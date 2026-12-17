package com.cwa.freshdocs.docs;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Builds {@code llms.txt} (an index of the pages) and {@code llms-full.txt} (all content concatenated) from a
 * documentation folder written by {@link PageFiles}.
 */
public final class LlmsPacker {

    public static final String INDEX_FILE = "llms.txt";
    public static final String FULL_FILE = "llms-full.txt";
    private static final String CHANGELOG_FILE = "changelog.md";

    /**
     * What was packed.
     *
     * @param changelog the changelog file that was included, if any
     */
    public record Result(Path index, Path full, int pageCount, Optional<Path> changelog) {
    }

    private LlmsPacker() {
    }

    public static Result pack(Path dir, String name, LocalDate date) {
        List<PageFiles.StoredPage> pages = PageFiles.read(dir);
        Optional<Path> changelogFile = findChangelog(dir);
        try {
            Optional<String> changelog = changelogFile.isPresent()
                    ? Optional.of(Files.readString(changelogFile.get(), StandardCharsets.UTF_8).strip())
                    : Optional.empty();
            Path index = dir.resolve(INDEX_FILE);
            Path full = dir.resolve(FULL_FILE);
            Files.writeString(index, index(name, date, pages, changelog), StandardCharsets.UTF_8);
            Files.writeString(full, full(name, date, pages, changelog), StandardCharsets.UTF_8);
            return new Result(index, full, pages.size(), changelogFile);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static String index(String name, LocalDate date, List<PageFiles.StoredPage> pages, Optional<String> changelog) {
        StringBuilder out = new StringBuilder();
        out.append("# ").append(name).append("\n\n");
        out.append("> Documentation snapshot of ").append(name).append(", generated on ").append(date)
                .append(", ").append(pages.size()).append(pages.size() == 1 ? " page" : " pages").append(".\n\n");
        out.append("## Pages\n\n");
        for (PageFiles.StoredPage page : pages) {
            out.append("- [").append(escapeLinkText(titleOf(page))).append("](")
                    .append(toUnixPath(page.file())).append(")");
            if (!page.sourceUrl().isEmpty()) {
                out.append(": ").append(page.sourceUrl());
            }
            out.append('\n');
        }
        changelog.ifPresent(text -> out.append("\n## Changelog\n\n").append(withoutTitle(text)).append('\n'));
        return out.toString();
    }

    static String full(String name, LocalDate date, List<PageFiles.StoredPage> pages, Optional<String> changelog) {
        StringBuilder out = new StringBuilder();
        out.append("# ").append(name).append("\n\n");
        out.append("> Full documentation snapshot of ").append(name).append(", generated on ").append(date)
                .append(".\n");
        for (PageFiles.StoredPage page : pages) {
            out.append("\n---\n\n");
            if (!page.sourceUrl().isEmpty()) {
                out.append(PageFiles.sourceComment(page.sourceUrl())).append("\n\n");
            }
            out.append(page.body()).append('\n');
        }
        changelog.ifPresent(text -> out.append("\n---\n\n## Changelog\n\n").append(withoutTitle(text)).append('\n'));
        return out.toString();
    }

    private static String titleOf(PageFiles.StoredPage page) {
        return PageFiles.title(page.body()).orElseGet(() -> {
            String file = page.file().getFileName().toString();
            return file.substring(0, file.length() - ".md".length());
        });
    }

    /**
     * The changelog is a {@code CHANGELOG.md} file (any case) at the root of the folder.
     */
    private static Optional<Path> findChangelog(Path dir) {
        try (Stream<Path> files = Files.list(dir)) {
            return files.filter(Files::isRegularFile)
                    .filter(file -> file.getFileName().toString().equalsIgnoreCase(CHANGELOG_FILE))
                    .sorted()
                    .findFirst();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Drops a leading level-1 heading, since the changelog gets its own section heading.
     */
    private static String withoutTitle(String markdown) {
        if (markdown.startsWith("# ")) {
            int eol = markdown.indexOf('\n');
            return eol < 0 ? "" : markdown.substring(eol + 1).strip();
        }
        return markdown;
    }

    private static String escapeLinkText(String text) {
        return text.replace("\\", "\\\\").replace("[", "\\[").replace("]", "\\]");
    }

    private static String toUnixPath(Path path) {
        return path.toString().replace('\\', '/');
    }
}
