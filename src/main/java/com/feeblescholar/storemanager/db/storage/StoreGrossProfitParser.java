package com.feeblescholar.storemanager.db.storage;

import com.feeblescholar.storemanager.db.entities.StoreGrossProfit;
import org.jetbrains.annotations.NotNull;

public class StoreGrossProfitParser implements ContainerDSLParser<StoreGrossProfit> {

    @Override
    public StoreGrossProfit objectFromDSL(@NotNull String dsl) {
        StoreGrossProfit storeGrossProfit = new StoreGrossProfit();
        String[] pairs = dsl.split("#");
        for (String pair : pairs) {
            String[] keyValue = pair.split(":", 2);
            String key = keyValue[0].trim();
            String value = keyValue[1].trim();
            if (value.isEmpty() || value.equalsIgnoreCase("null")) {
                continue;
            }
            switch (key) {
                case "id" -> storeGrossProfit.setID(value);
                case "storeID" -> storeGrossProfit.setStoreID(value);
                case "grossProfit" -> storeGrossProfit.setGrossProfit(Double.parseDouble(value));
                default -> throw new IllegalStateException("Unexpected key: " + key);
            }
        }
        return storeGrossProfit;
    }
}
