package com.homework.repositories;

import java.util.*;
import java.util.function.Function;

public abstract class AbstractFileRepository<T, ID> implements Repository<T, ID>{

    private final Function<T, ID> idOf;
    private Map<ID, T> cache;
    protected boolean dirty = false;

    protected AbstractFileRepository(Function<T, ID> idOf) {
        this.idOf = idOf;
    }

    protected abstract List<T> readAll();
    protected abstract void writeAll(Collection<T> items);

    private Map<ID, T> cache() {
        if (cache == null) {
            Map<ID, T> m = new LinkedHashMap<>();
            for (T t : readAll()) {
                ID id = idOf.apply(t);
                if (m.putIfAbsent(id, t) != null) {
                    throw new IllegalStateException("Duplicate ID: " + id);
                }
            }
            cache = m;
        }
        return cache;
    }

    @Override
    public final synchronized List<T> getAll() {
        return List.copyOf(cache().values());
    }

    @Override
    public final synchronized Optional<T> getById(ID id) {
        return Optional.ofNullable(cache().get(id));
    }

    @Override
    public final synchronized void save(T t) {
        persist(t);
    }

    @Override
    public final synchronized void add(T t) {
        if (cache().containsKey(idOf.apply(t))) {
            throw new IllegalArgumentException("ID already exists: " + idOf.apply(t));
        }
        persist(t);
    }

    @Override
    public final synchronized void update(T t) {
        if (!cache().containsKey(idOf.apply(t))) {
            throw new NoSuchElementException("ID not found: " + idOf.apply(t));
        }
        persist(t);
    }

    @Override
    public synchronized void flush() {
        if (!dirty) return;
        writeAll(cache.values());
        dirty = false;
    }

    @Override
    public synchronized void remove(ID id) {
        if (cache().remove(id) == null) {
            throw new NoSuchElementException("ID not found: " + id);
        }
        dirty = true;
    }

    private void persist(T t) {
        cache().put(idOf.apply(t), t);
        dirty = true;
    }
}
