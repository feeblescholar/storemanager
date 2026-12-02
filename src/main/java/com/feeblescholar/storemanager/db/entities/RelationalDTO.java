package com.feeblescholar.storemanager.db.entities;

/**
 * Interface of DTOs that link a parent entity (<i>uuid1</i>) to a child entity (<i>uuid2</i>).
 */
public interface RelationalDTO {
    /**
     * @return The ID of the relation itself.
     */
    String id();

    /**
     * @return The ID of the parent entity.
     */
    String uuid1();

    /**
     * @return The ID of the child entity.
     */
    String uuid2();
}
