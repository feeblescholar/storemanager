package com.feeblescholar.storemanager.db.entities;

import org.jetbrains.annotations.NotNull;

/**
 * The gross profit of a store, calculated from its inventory. It refers to the store by ID, as names can change.
 */
public class StoreGrossProfit extends AbstractEntity implements Transferable<StoreGrossProfitDTO> {
    private String storeID;
    private double grossProfit;

    public StoreGrossProfit() {
        super();
    }

    public StoreGrossProfit(@NotNull String storeID, double grossProfit) {
        super();
        this.storeID = storeID;
        this.grossProfit = grossProfit;
    }

    @Override
    public StoreGrossProfitDTO toDTO() {
        return new StoreGrossProfitDTO(id, storeID, grossProfit);
    }

    @Override
    public void updateFromDTO(@NotNull StoreGrossProfitDTO storeGrossProfitDTO) {
        this.storeID = storeGrossProfitDTO.storeID();
        this.grossProfit = storeGrossProfitDTO.grossProfit();
    }

    public String getStoreID() {
        return storeID;
    }

    public void setStoreID(@NotNull String storeID) {
        this.storeID = storeID;
    }

    public double getGrossProfit() {
        return grossProfit;
    }

    public void setGrossProfit(double grossProfit) {
        this.grossProfit = grossProfit;
    }
}
