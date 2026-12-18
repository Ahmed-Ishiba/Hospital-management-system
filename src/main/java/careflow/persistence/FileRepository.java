package careflow.persistence;

// Stores entities in memory and persists every change through the storage adapter.
//he repository loads the file into a LinkedHashMap.
import careflow.core.exception.DataCorruptionException;
import careflow.persistence.Serializer;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

public class FileRepository<T, ID> implements Repository<T, ID> {

    private final Path file;
    private final Serializer<T> serializer;
    private final StorageAdapter storage;
    private final Function<T, ID> idExtractor;

    private final Map<ID, T> entities = new LinkedHashMap<>();

    public FileRepository(
            Path file,
            Serializer<T> serializer,
            StorageAdapter storage,
            Function<T, ID> idExtractor) {

        this.file = Objects.requireNonNull(file, "file");
        this.serializer = Objects.requireNonNull(serializer, "serializer");
        this.storage = Objects.requireNonNull(storage, "storage");
        this.idExtractor = Objects.requireNonNull(idExtractor, "idExtractor");

        load();
    }

    @Override
    public synchronized List<T> findAll() {
        return new ArrayList<>(entities.values());
    }

    @Override
    public synchronized Optional<T> findById(ID id) {
        if (id == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(entities.get(id));
    }

    @Override
    public synchronized Optional<T> findBy(Predicate<T> predicate) {
        Objects.requireNonNull(predicate, "predicate");

        return entities.values()
                .stream()
                .filter(predicate)
                .findFirst();
    }

    @Override
    public synchronized void save(T entity) {
        Objects.requireNonNull(entity, "entity");

        ID id = Objects.requireNonNull(
                idExtractor.apply(entity),
                "entity ID"
        );

        T previous = entities.put(id, entity);

        try {
            persist();
        } catch (RuntimeException exception) {
            if (previous == null) {
                entities.remove(id);
            } else {
                entities.put(id, previous);
            }

            throw exception;
        }
    }

    @Override
    public synchronized void delete(ID id) {
        if (id == null || !entities.containsKey(id)) {
            return;
        }

        T removed = entities.remove(id);

        try {
            persist();
        } catch (RuntimeException exception) {
            entities.put(id, removed);
            throw exception;
        }
    }

    protected void load() {
        List<String> lines = storage.read(file);

        if (lines.isEmpty()) {
            return;
        }

        if (!lines.get(0).equals(serializer.header())) {
            throw new DataCorruptionException(
                    "Unexpected CSV header in " + file,
                    1
            );
        }

        Map<ID, T> loadedEntities = new LinkedHashMap<>();

        for (int index = 1; index < lines.size(); index++) {
            String row = lines.get(index);

            if (row.isBlank()) {
                continue;
            }

            int lineNumber = index + 1;

            try {
                T entity = serializer.fromRow(row);

                if (entity == null) {
                    throw new IllegalArgumentException(
                            "Serializer returned null"
                    );
                }

                ID id = Objects.requireNonNull(
                        idExtractor.apply(entity),
                        "Entity ID cannot be null"
                );

                if (loadedEntities.containsKey(id)) {
                    throw new IllegalArgumentException(
                            "Duplicate entity ID: " + id
                    );
                }

                loadedEntities.put(id, entity);

            } catch (RuntimeException exception) {
                throw new DataCorruptionException(
                        "Invalid data in " + file,
                        lineNumber,
                        exception
                );
            }
        }

        entities.putAll(loadedEntities);
    }

    protected void persist() {
        List<String> lines = new ArrayList<>();

        lines.add(serializer.header());

        for (T entity : entities.values()) {
            lines.add(serializer.toRow(entity));
        }

        storage.write(file, lines);
    }
}