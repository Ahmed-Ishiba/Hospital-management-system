package careflow.persistence;

// Creates and restores backup copies of application data files.

import careflow.core.exception.PersistenceException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class BackupManager {

    private final Path backupDirectory;

    public BackupManager(Path dataDirectory) {
        if (dataDirectory == null) {
            throw new IllegalArgumentException(
                    "Data directory cannot be null"
            );
        }

        backupDirectory = dataDirectory.resolve("backup");
    }

    public void backup(Path source) {
        try {
            if (!Files.exists(source)) {
                return;
            }

            Files.createDirectories(backupDirectory);

            Path destination = backupDirectory.resolve(
                    source.getFileName() + ".bak"
            );

            Files.copy(
                    source,
                    destination,
                    StandardCopyOption.REPLACE_EXISTING
            );

        } catch (IOException exception) {
            throw new PersistenceException(
                    "Could not back up " + source,
                    exception
            );
        }
    }

    public boolean restore(Path destination) {
        Path backup = backupDirectory.resolve(
                destination.getFileName() + ".bak"
        );

        if (!Files.exists(backup)) {
            return false;
        }

        try {
            Files.copy(
                    backup,
                    destination,
                    StandardCopyOption.REPLACE_EXISTING
            );

            return true;

        } catch (IOException exception) {
            throw new PersistenceException(
                    "Could not restore " + destination,
                    exception
            );
        }
    }
}