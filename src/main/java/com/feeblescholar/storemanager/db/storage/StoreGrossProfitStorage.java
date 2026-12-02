package com.feeblescholar.storemanager.db.storage;

import com.feeblescholar.storemanager.db.entities.StoreGrossProfit;
import com.feeblescholar.storemanager.db.entities.StoreGrossProfitDTO;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class StoreGrossProfitStorage extends AbstractStorage<StoreGrossProfit>
        implements StorageCommand<StoreGrossProfitDTO> {
    public StoreGrossProfitStorage(@NotNull ContainerDSLParser<StoreGrossProfit> parserStrategy,
                                   @NotNull ContainerDSLGenerator<StoreGrossProfit> generatorStrategy) {
        super(parserStrategy, generatorStrategy);
    }

    @Override
    public void create(@NotNull StoreGrossProfitDTO dto) {
        StoreGrossProfit storeGrossProfit = new StoreGrossProfit();
        storeGrossProfit.updateFromDTO(dto);
        add(storeGrossProfit);
    }

    @Override
    public StoreGrossProfitDTO read(@NotNull String uuid) {
        return findWithID(uuid).toDTO();
    }

    @Override
    public List<StoreGrossProfitDTO> readAll() {
        return storage.values().stream().map(StoreGrossProfit::toDTO).toList();
    }

    @Override
    public void update(@NotNull String uuid, @NotNull StoreGrossProfitDTO dto) {
        findWithID(uuid).updateFromDTO(dto);
    }

    @Override
    public void delete(@NotNull String uuid) {
        removeWithID(uuid);
    }
}
