package careflow.persistence;

// Creates repositories using the configured data directory and CSV storage.

import careflow.security.User;

import java.nio.file.Path;
import java.util.Objects;

public class RepositoryFactory {

    private final Path dataDirectory;
    private final StorageAdapter storage;

    public RepositoryFactory(Path dataDirectory) {
        this(dataDirectory, new CsvStorageAdapter());
    }

    public RepositoryFactory(
            Path dataDirectory,
            StorageAdapter storage) {

        this.dataDirectory = Objects.requireNonNull(
                dataDirectory,
                "dataDirectory"
        );

        this.storage = Objects.requireNonNull(
                storage,
                "storage"
        );
    }

    public Repository<User, String> userRepository() {
        return new FileRepository<>(
                dataDirectory.resolve("users.csv"),
                new UserCsvSerializer(),
                storage,
                User::getId
        );
    }
}