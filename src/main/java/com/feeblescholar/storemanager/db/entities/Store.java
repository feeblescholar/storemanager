package com.feeblescholar.storemanager.db.entities;

import org.jetbrains.annotations.NotNull;

public class Store extends AbstractEntity implements Transferable<StoreDTO> {
    private String name;
    private String address;

    public Store() {
        super();
    }

    public Store(@NotNull String name, @NotNull String address) {
        super();
        this.name = name;
        this.address = address;
    }

    @Override
    public StoreDTO toDTO() {
        return new StoreDTO(id, name, address);
    }

    @Override
    public void updateFromDTO(@NotNull StoreDTO storeDTO) {
        this.name = storeDTO.name();
        this.address = storeDTO.address();
    }

    public String getName() {
        return name;
    }

    public void setName(@NotNull String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(@NotNull String address) {
        this.address = address;
    }
}
