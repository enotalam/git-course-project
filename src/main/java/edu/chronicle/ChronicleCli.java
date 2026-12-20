package edu.chronicle;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;


public final class ChronicleCli {
    private ChronicleCli() {}

    public static void main(String[] args) {
        try {
            run(args);
        } catch (IOException | IllegalArgumentException | java.time.DateTimeException e) {
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        }
    }

    static void run(String[] args) throws IOException {
        if (args.length == 0) {
            throw new IllegalArgumentException("Usage: add <text> | list [--limit N] (UTC journal) | search <YYYY-MM-DD>");
        }
        Path path = Path.of(System.getProperty("chronicle.file", "journal.txt"));
        Journal journal = new Journal(path, Clock.systemUTC());
        switch (args[0]) {
            case "add":
                if (args.length < 2) {
                    throw new IllegalArgumentException("add requires text.");
                }
                journal.add(String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)));
                System.out.println("Entry added.");
                break;
            case "list": {
                long limit = parseListLimit(args);
                lastEntries(journal.list(), limit).forEach(System.out::println);
                break;
            }
            case "search":
                if (args.length != 2) {
                    throw new IllegalArgumentException("search requires one ISO date.");
                }
                journal.search(LocalDate.parse(args[1])).forEach(System.out::println);
                break;
            default:
                throw new IllegalArgumentException("Unknown command: " + args[0]);
        }

    }
    static long parseListLimit(String[] args) {
        if (args.length == 1) {
            return Long.MAX_VALUE;
        }
        if (args.length == 3 && "--limit".equals(args[1])) {
            try {
                long limit = Long.parseLong(args[2]);
                if (limit > 0) {
                    return limit;
                }
            } catch (NumberFormatException e) {
                // не число: сработает сообщение об ошибке ниже
            }
        }
        throw new IllegalArgumentException("Usage: list [--limit N], where N is a positive integer.");
    }

    static List<String> lastEntries(List<String> entries, long limit) {
        int from = (int) Math.max(0L, entries.size() - limit);
        return entries.subList(from, entries.size());
    }
}
