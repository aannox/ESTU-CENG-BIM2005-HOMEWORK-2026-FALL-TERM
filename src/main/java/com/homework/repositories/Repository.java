package com.homework.repositories;

import java.util.List;
import java.util.Optional;

/**
 * @param <T> Type of serialized object for example: Product is type we store so it is Product
 * @param <ID> Identifier type of serialized object for example: Product.id() -> int, so it is Integer
*/
public interface Repository<T, ID> {

    void save(T t);

    Optional<T> getById(ID id);

    List<T> getAll();

    void add(T t);

    void update(T t);

    void flush();

    void remove(ID id);
}
