package com.feeblescholar.db.entities;

/**
 * The gross profit of a store, calculated from its inventory. It refers to the store by ID, as names can change.
 */
public class StoreGrossProfit extends AbstractEntity implements Transferable<StoreGrossProfitDTO> {
    private String storeID;
    private double grossProfit;

    public StoreGrossProfit() {
        super();
    }

    public StoreGrossProfit(String storeID, double grossProfit) {
        super();
        this.storeID = storeID;
        this.grossProfit = grossProfit;
    }

    @Override
    public StoreGrossProfitDTO toDTO() {
        return new StoreGrossProfitDTO(id, storeID, grossProfit);
    }

    @Override
    public void updateFromDTO(StoreGrossProfitDTO storeGrossProfitDTO) {
        this.storeID = storeGrossProfitDTO.storeID();
        this.grossProfit = storeGrossProfitDTO.grossProfit();
    }

    public String getStoreID() {
        return storeID;
    }

    public void setStoreID(String storeID) {
        this.storeID = storeID;
    }

    public double getGrossProfit() {
        return grossProfit;
    }

    public void setGrossProfit(double grossProfit) {
        this.grossProfit = grossProfit;
    }
}
