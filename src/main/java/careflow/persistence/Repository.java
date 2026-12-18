package careflow.persistence;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

public interface Repository<T, ID> {

    List<T> findAll();

    Optional<T> findById(ID id);

    Optional<T> findBy(Predicate<T> predicate);

    void save(T entity);

    void delete(ID id);
}