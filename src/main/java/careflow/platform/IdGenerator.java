package careflow.platform;

// Generates unique identifiers and persists their counters between restarts.

import careflow.core.exception.PersistenceException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class IdGenerator {

    private final Path sequenceFile;
    private final Clock clock;
    private final Map<String, Long> counters = new LinkedHashMap<>();

    public IdGenerator(Path dataDirectory) {
        this(dataDirectory, new SystemClock());
    }

    public IdGenerator(Path dataDirectory, Clock clock) {
        if (dataDirectory == null || clock == null) {
            throw new IllegalArgumentException(
                    "Data directory and clock cannot be null"
            );
        }

        this.sequenceFile = dataDirectory.resolve("sequences.csv");
        this.clock = clock;

        loadCounters();
    }

    public synchronized String next(String prefix) {
        if (prefix == null || prefix.isBlank()
                || prefix.contains(",")
                || prefix.contains("\n")) {
            throw new IllegalArgumentException("Invalid ID prefix");
        }

        String normalizedPrefix = prefix.trim();
        String sequenceKey = getSequenceKey(normalizedPrefix);

        long number = counters.getOrDefault(
                sequenceKey,
                initialValue(normalizedPrefix)
        );

        counters.put(sequenceKey, number + 1);

        try {
            saveCounters();
        } catch (RuntimeException exception) {
            if (number == initialValue(normalizedPrefix)) {
                counters.remove(sequenceKey);
            } else {
                counters.put(sequenceKey, number);
            }

            throw exception;
        }

        return formatId(normalizedPrefix, number);
    }

    public String nextId(String prefix) {
        return next(prefix);
    }

    private String getSequenceKey(String prefix) {
        if ("INV".equals(prefix)) {
            return prefix + "-" + clock.today().getYear();
        }

        return prefix;
    }

    private long initialValue(String prefix) {
        if ("P".equals(prefix)) {
            return 1001;
        }

        return 1;
    }

    private String formatId(String prefix, long number) {
        if ("INV".equals(prefix)) {
            return String.format(
                    "%s-%d-%04d",
                    prefix,
                    clock.today().getYear(),
                    number
            );
        }

        if ("D".equals(prefix)) {
            return String.format("%s-%02d", prefix, number);
        }

        if ("P".equals(prefix)) {
            return String.format("%s-%04d", prefix, number);
        }

        return String.format("%s-%04d", prefix, number);
    }

    private void loadCounters() {
        if (!Files.exists(sequenceFile)) {
            return;
        }

        try {
            List<String> lines = Files.readAllLines(
                    sequenceFile,
                    StandardCharsets.UTF_8
            );

            for (int index = 1; index < lines.size(); index++) {
                String line = lines.get(index);

                if (line.isBlank()) {
                    continue;
                }

                String[] fields = line.split(",", -1);

                if (fields.length != 2) {
                    throw new IllegalArgumentException(
                            "Invalid sequence row"
                    );
                }

                counters.put(
                        fields[0],
                        Long.parseLong(fields[1])
                );
            }

        } catch (IOException | RuntimeException exception) {
            throw new PersistenceException(
                    "Could not load ID sequences from " + sequenceFile,
                    exception
            );
        }
    }

    private void saveCounters() {
        Path temporaryFile = sequenceFile.resolveSibling(
                sequenceFile.getFileName() + ".tmp"
        );

        try {
            Path parent = sequenceFile.toAbsolutePath().getParent();
            Files.createDirectories(parent);

            List<String> lines = new java.util.ArrayList<>();
            lines.add("prefix,nextValue");

            for (Map.Entry<String, Long> entry : counters.entrySet()) {
                lines.add(entry.getKey() + "," + entry.getValue());
            }

            Files.write(
                    temporaryFile,
                    lines,
                    StandardCharsets.UTF_8
            );

            try {
                Files.move(
                        temporaryFile,
                        sequenceFile,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                );

            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(
                        temporaryFile,
                        sequenceFile,
                        StandardCopyOption.REPLACE_EXISTING
                );
            }

        } catch (IOException exception) {
            try {
                Files.deleteIfExists(temporaryFile);
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }

            throw new PersistenceException(
                    "Could not save ID sequences to " + sequenceFile,
                    exception
            );
        }
    }
}