package com.feeblescholar.storemanager.db.storage;

import com.feeblescholar.storemanager.db.entities.StoreGrossProfit;
import org.jetbrains.annotations.NotNull;

public class StoreGrossProfitGenerator implements ContainerDSLGenerator<StoreGrossProfit> {

    @Override
    public String objectToDSL(@NotNull StoreGrossProfit storeGrossProfit) {
        return "id: " + storeGrossProfit.getID() +
                " # storeID: " + storeGrossProfit.getStoreID() +
                " # grossProfit: " + storeGrossProfit.getGrossProfit();
    }
}
