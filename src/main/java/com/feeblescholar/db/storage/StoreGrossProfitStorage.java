package com.feeblescholar.db.storage;

import com.feeblescholar.db.entities.StoreGrossProfit;
import com.feeblescholar.db.entities.StoreGrossProfitDTO;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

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
        return storage.values().stream().map(StoreGrossProfit::toDTO).collect(Collectors.toCollection(ArrayList::new));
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
