/*
 * Serializer.java - maps one aggregate type to and from a CSV data row.
 * header() supplies the column line written once per file; toRow/fromRow convert records.
 */
package careflow.persistence;

public interface Serializer<T> {

    String header();

    String toRow(T entity);

    T fromRow(String row);
}