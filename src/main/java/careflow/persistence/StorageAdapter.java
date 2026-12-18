/*
 * StorageAdapter.java - low-level file access contract for repositories.
 * Implementations read all lines from a file and write a complete file safely.
 */
package careflow.persistence;

import java.nio.file.Path;
import java.util.List;

public interface StorageAdapter {

    List<String> read(Path file);

    void write(Path file, List<String> lines);
}