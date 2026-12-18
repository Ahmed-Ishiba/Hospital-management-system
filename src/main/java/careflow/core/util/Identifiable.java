/*
 * Identifiable.java - common contract for domain objects that expose a stable String id.
 * Services and repositories rely on getId() when storing or looking up records.
 */
package careflow.core.util;
public interface Identifiable {


    String getId();
}
