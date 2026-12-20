package edu.chronicle;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class ListLimitTest {
    @TempDir Path directory;

    @AfterEach void clearProperty() {
        System.clearProperty("chronicle.file");
    }

    private List<String> runList(Path file, String... options) throws Exception {
        System.setProperty("chronicle.file", file.toString());
        String[] args = new String[options.length + 1];
        args[0] = "list";
        System.arraycopy(options, 0, args, 1, options.length);
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        try {
            ChronicleCli.run(args);
        } finally {
            System.setOut(original);
        }
        return buffer.toString(StandardCharsets.UTF_8).lines().collect(Collectors.toList());
    }

    private Path journalWithThreeEntries() throws Exception {
        Path file = directory.resolve("journal.txt");
        Files.write(file, List.of("Первая", "Вторая", "Третья"), StandardCharsets.UTF_8);
        return file;
    }

    @Test void withoutLimitPrintsWholeJournal() throws Exception {
        assertEquals(List.of("Первая", "Вторая", "Третья"), runList(journalWithThreeEntries()));
    }

    @Test void limitPrintsLastEntriesInFileOrder() throws Exception {
        assertEquals(List.of("Вторая", "Третья"), runList(journalWithThreeEntries(), "--limit", "2"));
    }

    @Test void limitGreaterThanEntryCountPrintsAllEntries() throws Exception {
        assertEquals(List.of("Первая", "Вторая", "Третья"), runList(journalWithThreeEntries(), "--limit", "5"));
    }

    @Test void missingJournalGivesEmptyResultAndIsNotCreated() throws Exception {
        Path file = directory.resolve("missing.txt");
        assertTrue(runList(file, "--limit", "3").isEmpty());
        assertFalse(Files.exists(file));
    }

    @Test void emptyJournalGivesEmptyResult() throws Exception {
        Path file = directory.resolve("empty.txt");
        Files.write(file, new byte[0]);
        assertTrue(runList(file, "--limit", "3").isEmpty());
        assertEquals(0, Files.size(file));
    }

    @Test void invalidLimitIsRejectedAndJournalStaysUnchanged() throws Exception {
        Path file = journalWithThreeEntries();
        byte[] before = Files.readAllBytes(file);
        for (String[] options : new String[][] {
                {"--limit"}, {"--limit", "0"}, {"--limit", "-1"}, {"--limit", "abc"}, {"--limit", "2", "3"}}) {
            assertThrows(IllegalArgumentException.class, () -> runList(file, options));
        }
        assertArrayEquals(before, Files.readAllBytes(file));
    }
}