package com.cwa.freshdocs.docs;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Reads and writes the Markdown page files of a documentation folder: {@code <dir>/pages/NN-slug.md}, whose first
 * line is an HTML comment holding the source URL.
 */
public final class PageFiles {

    public static final String PAGES_DIR = "pages";

    static final Pattern PAGE_FILE = Pattern.compile("\\d+-.*\\.md");
    private static final Pattern SOURCE_COMMENT = Pattern.compile("^<!--\\s*source:\\s*(.*?)\\s*-->$");
    private static final int MAX_SLUG_LENGTH = 60;

    /**
     * A page to write.
     */
    public record Page(String sourceUrl, String content) {
    }

    /**
     * A page file read back from disk.
     *
     * @param file      the file, relative to the documentation folder
     * @param sourceUrl the source URL from the first line, empty if missing
     * @param body      the content after the source comment
     */
    public record StoredPage(Path file, String sourceUrl, String body) {
    }

    private PageFiles() {
    }

    /**
     * Writes the pages to {@code <dir>/pages}, numbered in order. Page files left by an earlier run are removed
     * first, so the folder only holds this crawl.
     *
     * @return the written files
     */
    public static List<Path> write(Path dir, List<Page> pages) {
        Path pagesDir = dir.resolve(PAGES_DIR);
        try {
            Files.createDirectories(pagesDir);
            for (Path old : list(pagesDir)) {
                Files.delete(old);
            }
            int width = Math.max(2, String.valueOf(pages.size()).length());
            List<Path> written = new ArrayList<>();
            for (int i = 0; i < pages.size(); i++) {
                Page page = pages.get(i);
                String name = String.format(Locale.ROOT, "%0" + width + "d-%s.md", i + 1, slug(page.sourceUrl()));
                Path file = pagesDir.resolve(name);
                Files.writeString(file, render(page), StandardCharsets.UTF_8);
                written.add(file);
            }
            return written;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Reads the page files of {@code <dir>/pages}, in file name order.
     */
    public static List<StoredPage> read(Path dir) {
        Path pagesDir = dir.resolve(PAGES_DIR);
        if (!Files.isDirectory(pagesDir)) {
            return List.of();
        }
        try {
            List<StoredPage> pages = new ArrayList<>();
            for (Path file : list(pagesDir)) {
                pages.add(parse(dir.relativize(file), Files.readString(file, StandardCharsets.UTF_8)));
            }
            return pages;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static String render(Page page) {
        String content = page.content().strip();
        return sourceComment(page.sourceUrl()) + "\n\n" + content + "\n";
    }

    static String sourceComment(String url) {
        // "--" cannot appear inside an HTML comment.
        return "<!-- source: " + url.replace("--", "%2D%2D") + " -->";
    }

    static StoredPage parse(Path file, String text) {
        int eol = text.indexOf('\n');
        String firstLine = (eol < 0 ? text : text.substring(0, eol)).strip();
        Matcher matcher = SOURCE_COMMENT.matcher(firstLine);
        if (!matcher.matches()) {
            return new StoredPage(file, "", text.strip());
        }
        String body = eol < 0 ? "" : text.substring(eol + 1).strip();
        return new StoredPage(file, matcher.group(1), body);
    }

    /**
     * Turns a URL into a file-name slug built from its path, e.g. {@code /docs/Getting_Started} becomes
     * {@code docs-getting-started}. The site root becomes {@code index}.
     */
    static String slug(String url) {
        String path = Optional.ofNullable(url).map(PageFiles::pathOf).orElse("");
        String slug = path.toLowerCase(Locale.ROOT)
                .replaceAll("\\.(html?|md|php|aspx?)$", "")
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (slug.length() > MAX_SLUG_LENGTH) {
            slug = slug.substring(0, MAX_SLUG_LENGTH).replaceAll("-+$", "");
        }
        return slug.isEmpty() ? "index" : slug;
    }

    private static String pathOf(String url) {
        try {
            String path = URI.create(url.strip()).getPath();
            return path == null ? "" : path;
        } catch (IllegalArgumentException e) {
            return url;
        }
    }

    /**
     * Returns the first level-1 heading of a Markdown text, or else its first heading of any level, ignoring code
     * blocks.
     */
    public static Optional<String> title(String markdown) {
        String firstHeading = null;
        boolean inCode = false;
        for (String line : markdown.lines().toList()) {
            String stripped = line.strip();
            if (stripped.startsWith("```") || stripped.startsWith("~~~")) {
                inCode = !inCode;
                continue;
            }
            if (inCode || !line.startsWith("#")) {
                continue;
            }
            int level = 0;
            while (level < line.length() && line.charAt(level) == '#') {
                level++;
            }
            if (level > 6 || level == line.length() || line.charAt(level) != ' ') {
                continue;
            }
            String text = line.substring(level).replaceAll("\\s#+\\s*$", "").strip();
            if (text.isEmpty()) {
                continue;
            }
            if (level == 1) {
                return Optional.of(text);
            }
            if (firstHeading == null) {
                firstHeading = text;
            }
        }
        return Optional.ofNullable(firstHeading);
    }

    private static List<Path> list(Path pagesDir) throws IOException {
        try (Stream<Path> files = Files.list(pagesDir)) {
            return files.filter(Files::isRegularFile)
                    .filter(file -> PAGE_FILE.matcher(file.getFileName().toString()).matches())
                    .sorted()
                    .toList();
        }
    }
}
