package com.feeblescholar.storemanager.db.storage;

import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * <i>StorageCommand</i> allows CRUD operations on containers using unique UUIDs and DTOs.
 */
public interface StorageCommand<T> {
    /**
     * Adds a new entity with the values of the DTO. The ID of the DTO is ignored, as the entity gets a generated one.
     */
    void create(@NotNull T dto);

    /**
     * @param uuid The ID of the entity.
     * @return The entity in a DTO.
     * @throws java.util.NoSuchElementException If there is no entity with the given ID.
     */
    T read(@NotNull String uuid);

    /**
     * @return Every entity in a DTO, in the order they were added.
     */
    List<T> readAll();

    /**
     * Overwrites the values of the entity with the ones in the DTO.
     * @param uuid The ID of the entity.
     * @throws java.util.NoSuchElementException If there is no entity with the given ID.
     */
    void update(@NotNull String uuid, @NotNull T dto);

    /**
     * @param uuid The ID of the entity.
     * @throws java.util.NoSuchElementException If there is no entity with the given ID.
     */
    void delete(@NotNull String uuid);

    /**
     * Serializes the whole container to DSL.
     */
    String toDSL();

    /**
     * Replaces the contents of the container with the objects parsed from DSL.
     * @param containerDSL The container in DSL.
     */
    void fromDSL(@NotNull String containerDSL);
}
