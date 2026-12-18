package careflow.persistence;

import java.nio.file.Path;
import java.util.List;

public interface StorageAdapter {

    List<String> read(Path file);

    void write(Path file, List<String> lines);
}