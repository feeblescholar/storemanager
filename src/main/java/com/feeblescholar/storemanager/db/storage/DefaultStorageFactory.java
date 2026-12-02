package com.feeblescholar.storemanager.db.storage;

import com.feeblescholar.storemanager.db.entities.Employee;
import com.feeblescholar.storemanager.db.entities.InventoryRelation;
import com.feeblescholar.storemanager.db.entities.InventoryRelationDTO;
import com.feeblescholar.storemanager.db.entities.Product;
import com.feeblescholar.storemanager.db.entities.Relation;
import com.feeblescholar.storemanager.db.entities.RelationDTO;
import com.feeblescholar.storemanager.db.entities.Store;
import com.feeblescholar.storemanager.db.entities.StoreGrossProfit;
import org.jetbrains.annotations.NotNull;

public class DefaultStorageFactory implements AbstractStorageFactory {

    @Override
    public <T> StorageCommand<T> createStorage(@NotNull StorageType storageType) {
        return (StorageCommand<T>) switch (storageType) {
            case PRODUCT -> new ProductStorage(new ProductParser(), new ProductGenerator());
            case EMPLOYEE -> new EmployeeStorage(new EmployeeParser(), new EmployeeGenerator());
            case STORE -> new StoreStorage(new StoreParser(), new StoreGenerator());
            case STORE_GROSS_PROFIT -> new StoreGrossProfitStorage(new StoreGrossProfitParser(),
                    new StoreGrossProfitGenerator());
            default -> throw new IllegalArgumentException("Invalid storage type: " + storageType);
        };
    }

    @Override
    public JunctionCommand<RelationDTO> createJunction() {
        return new Junction<>(new JunctionParser(), new JunctionGenerator(), Relation::new);
    }

    @Override
    public JunctionCommand<InventoryRelationDTO> createInventoryJunction() {
        return new Junction<>(new InventoryParser(), new InventoryGenerator(), InventoryRelation::new);
    }

    @Override
    public ProductStorage createProductStorage(@NotNull ContainerDSLParser<Product> customParser,
                                               @NotNull ContainerDSLGenerator<Product> customGenerator) {
        return new ProductStorage(customParser, customGenerator);
    }

    @Override
    public EmployeeStorage createEmployeeStorage(@NotNull ContainerDSLParser<Employee> customParser,
                                                 @NotNull ContainerDSLGenerator<Employee> customGenerator) {
        return new EmployeeStorage(customParser, customGenerator);
    }

    @Override
    public StoreStorage createStoreStorage(@NotNull ContainerDSLParser<Store> customParser,
                                           @NotNull ContainerDSLGenerator<Store> customGenerator) {
        return new StoreStorage(customParser, customGenerator);
    }

    @Override
    public StoreGrossProfitStorage createStoreGrossProfitStorage(
            @NotNull ContainerDSLParser<StoreGrossProfit> customParser,
            @NotNull ContainerDSLGenerator<StoreGrossProfit> customGenerator) {
        return new StoreGrossProfitStorage(customParser, customGenerator);
    }

    @Override
    public Junction<Relation, RelationDTO> createJunction(@NotNull ContainerDSLParser<Relation> customParser,
                                                          @NotNull ContainerDSLGenerator<Relation> customGenerator) {
        return new Junction<>(customParser, customGenerator, Relation::new);
    }

    @Override
    public Junction<InventoryRelation, InventoryRelationDTO> createInventoryJunction(
            @NotNull ContainerDSLParser<InventoryRelation> customParser,
            @NotNull ContainerDSLGenerator<InventoryRelation> customGenerator) {
        return new Junction<>(customParser, customGenerator, InventoryRelation::new);
    }
}
