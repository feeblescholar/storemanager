package com.feeblescholar.storemanager.db.storage;

import com.feeblescholar.storemanager.db.entities.RelationalDTO;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * <i>JunctionCommand</i> allows operations on parent-child relations, identified by the parent and child UUIDs.
 */
public interface JunctionCommand<D extends RelationalDTO> {

    /**
     * Adds a new relation between the parent and the child of the DTO. The ID of the DTO is ignored, as the relation
     * gets a generated one.
     * @throws IllegalStateException If the two are already related.
     */
    void addRelation(@NotNull D dto);

    /**
     * @return The relation between the given parent and child.
     * @throws java.util.NoSuchElementException If they are not related.
     */
    D getRelation(@NotNull String parentUUID, @NotNull String childUUID);

    /**
     * @return The relations of the parent, one for each of its children.
     */
    List<D> getRelationsWithParent(@NotNull String parentUUID);

    /**
     * @return The relations of the child, one for each of its parents.
     */
    List<D> getRelationsWithChild(@NotNull String childUUID);

    /**
     * Overwrites the values of the relation between the parent and the child of the DTO.
     * @throws java.util.NoSuchElementException If they are not related.
     */
    void updateRelation(@NotNull D dto);

    /**
     * Removes the relation between the given parent and child, if there is one.
     */
    void removeRelation(@NotNull String parentUUID, @NotNull String childUUID);

    /**
     * Removes every relation of the parent.
     */
    void removeAllChildren(@NotNull String parentUUID);

    /**
     * Removes every relation of the child, whichever parent it belongs to.
     */
    void removeIfHasChild(@NotNull String childUUID);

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
