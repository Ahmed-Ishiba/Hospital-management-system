package careflow.persistence;

public interface Serializer<T> {

    String header();

    String toRow(T entity);

    T fromRow(String row);
}