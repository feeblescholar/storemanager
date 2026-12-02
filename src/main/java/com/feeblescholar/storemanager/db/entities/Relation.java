package com.feeblescholar.storemanager.db.entities;

import org.jetbrains.annotations.NotNull;

public class Relation extends AbstractRelation implements Transferable<RelationDTO> {

    public Relation() {
        super(null, null);
    }

    public Relation(@NotNull String uuid1, @NotNull String uuid2) {
        super(uuid1, uuid2);
    }

    @Override
    public RelationDTO toDTO() {
        return new RelationDTO(id, uuid1, uuid2);
    }

    @Override
    public void updateFromDTO(@NotNull RelationDTO newData) {
        this.uuid1 = newData.uuid1();
        this.uuid2 = newData.uuid2();
    }
}
