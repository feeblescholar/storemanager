package com.feeblescholar.storemanager.db.storage;

import com.feeblescholar.storemanager.db.entities.AbstractEntity;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

public abstract class AbstractStorage<T extends AbstractEntity> {
    protected final Map<String, T> storage;
    protected final ContainerDSLParser<T> parserStrategy;
    protected final ContainerDSLGenerator<T> generatorStrategy;

    protected AbstractStorage(@NotNull ContainerDSLParser<T> parserStrategy,
                              @NotNull ContainerDSLGenerator<T> generatorStrategy) {
        storage = new LinkedHashMap<>();
        this.parserStrategy = parserStrategy;
        this.generatorStrategy = generatorStrategy;
    }

    protected void add(@NotNull T entity) {
        if (storage.putIfAbsent(entity.getID(), entity) != null) {
            throw new IllegalStateException("Duplicate ID: " + entity.getID());
        }
    }

    protected T findWithID(@NotNull String uuid) {
        T entity = storage.get(uuid);
        if (entity == null) {
            throw new NoSuchElementException("No entity with ID: " + uuid);
        }
        return entity;
    }

    protected void removeWithID(@NotNull String uuid) {
        if (storage.remove(uuid) == null) {
            throw new NoSuchElementException("No entity with ID: " + uuid);
        }
    }

    public String toDSL() {
        return generatorStrategy.containerToDSL(new ArrayList<>(storage.values()));
    }

    public void fromDSL(@NotNull String containerDSL) {
        // Build the new contents first, so a duplicate ID or a parse error leaves the storage untouched.
        List<T> entities = parserStrategy.containerFromDSL(containerDSL);
        Map<String, T> loaded = new LinkedHashMap<>();
        for (T entity : entities) {
            if (loaded.putIfAbsent(entity.getID(), entity) != null) {
                throw new IllegalStateException("Duplicate ID: " + entity.getID());
            }
        }
        storage.clear();
        storage.putAll(loaded);
    }
}
