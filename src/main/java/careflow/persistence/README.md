## Dev notes

This folder is the persistence layer: it turns aggregates into CSV rows and keeps an
in-memory copy backed by files under the data directory (`data/` by default).

Files

- `Repository<T, ID>`: `findAll`, `findById`, `findBy(Predicate)`, `save`, `delete`.
- `Serializer<T>`: `header()`, `toRow(T)`, `fromRow(String)` — one per aggregate.
- `StorageAdapter`: `read(Path)` and `write(Path, List<String>)` for whole files.
- `CsvStorageAdapter`: UTF-8 line IO. Writing goes to `<file>.tmp`; if the target exists
  it is first copied to `backup/<file>.bak`, then the temp file is moved atomically
  (with a plain replace fallback).
- `CsvFormat`: escapes and parses CSV fields (commas, quotes, newlines).
- `FileRepository<T, ID>`: loads the CSV into a `LinkedHashMap<ID, T>` at construction,
  rewrites the whole file on every `save`/`delete`, and rolls the map back if the write
  fails.
- `UserCsvSerializer`: maps `User` to/from columns
  `id,username,fullName,role,passwordSalt,passwordHash,active`.
- `RepositoryFactory`: knows the data directory and storage adapter; currently exposes
  `userRepository()` which returns `FileRepository` over `users.csv`.

for loading a repository (`FileRepository.load`) this is how it works

```
    storage.read(file)
            |
     file missing? -- yes --> empty repository
            |
     header row matches serializer.header()? -- no --> DataCorruptionException(line 1)
            |
     for each following line:
        serializer.fromRow(row) -> id = idExtractor.apply(entity)
        null entity / null id / duplicate id? --> DataCorruptionException(line N)
            |
            v
     entities map ready for findAll/findById/findBy
```

for saving an entity (`FileRepository.save`) this is how it works

```
    id = idExtractor.apply(entity)
    previous = entities.put(id, entity)
            |
    persist(): header + serializer.toRow(...) for every entity
            |
    storage.write(file, lines)
            |
    write failed? -- yes --> restore previous entity in the map, rethrow PersistenceException
            |
            v
    saved in memory and on disk (with backup of the previous file)
```

Notes

- `RepositoryFactory` currently only builds the user repository; pharmacy and billing
  repositories are in-memory placeholders in `CareFlowApp` until serializers and factory
  methods exist for those aggregates.
- The CSV header is validated strictly, so an empty file is treated as an empty repository
  and the first save writes the header line.
- Data files live under `data/`; `.gitignore` excludes `data/*.tmp`, and backups are
  written to `data/backup/`.
