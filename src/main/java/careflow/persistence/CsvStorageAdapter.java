package careflow.persistence;

// Handles CSV file access, temporary writes, and backups.

import careflow.core.exception.PersistenceException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

public class CsvStorageAdapter implements StorageAdapter {

    @Override
    public List<String> read(Path file) {
        try {
            if (!Files.exists(file)) {
                return List.of();
            }

            return Files.readAllLines(file, StandardCharsets.UTF_8);

        } catch (IOException exception) {
            throw new PersistenceException(
                    "Could not read file: " + file,
                    exception
            );
        }
    }

    @Override
    public void write(Path file, List<String> lines) {
        Path temporaryFile = file.resolveSibling(file.getFileName() + ".tmp");

        try {
            Path parent = file.toAbsolutePath().getParent();

            if (parent != null) {
                Files.createDirectories(parent);
            }

            Files.write(
                    temporaryFile,
                    lines,
                    StandardCharsets.UTF_8
            );

            if (Files.exists(file)) {
                Path backupDirectory = parent.resolve("backup");
                Files.createDirectories(backupDirectory);

                Path backupFile = backupDirectory.resolve(
                        file.getFileName() + ".bak"
                );

                Files.copy(
                        file,
                        backupFile,
                        StandardCopyOption.REPLACE_EXISTING
                );
            }

            try {
                Files.move(
                        temporaryFile,
                        file,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                );

            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(
                        temporaryFile,
                        file,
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
                    "Could not write file: " + file,
                    exception
            );
        }
    }
}