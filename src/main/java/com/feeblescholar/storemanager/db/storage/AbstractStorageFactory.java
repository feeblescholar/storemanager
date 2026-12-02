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

/**
 * Creates the storages and junctions of the database. The variants with a custom parser and generator allow the DSL
 * format to be replaced, the others use the default one.
 */
public interface AbstractStorageFactory {
    /**
     * The kinds of storages {@link #createStorage(StorageType)} can create.
     */
    enum StorageType {
        PRODUCT,
        EMPLOYEE,
        STORE,
        STORE_GROSS_PROFIT,
        JUNCTION
    }

    /**
     * @param storageType The kind of storage to create, junctions are created with their own methods.
     * @throws IllegalArgumentException If the type is <i>JUNCTION</i>.
     */
    <T> StorageCommand<T> createStorage(@NotNull StorageType storageType);

    /**
     * Creates the junction of the relations between stores and employees: the parent (<i>uuid1</i>) is the store, the
     * child (<i>uuid2</i>) is the employee.
     */
    JunctionCommand<RelationDTO> createJunction();

    /**
     * Creates the junction of the inventory: the parent (<i>uuid1</i>) is the store, the child (<i>uuid2</i>) is the
     * product.
     */
    JunctionCommand<InventoryRelationDTO> createInventoryJunction();

    /**
     * @see #createStorage(StorageType)
     */
    ProductStorage createProductStorage(@NotNull ContainerDSLParser<Product> customParser,
                                               @NotNull ContainerDSLGenerator<Product> customGenerator);

    /**
     * @see #createStorage(StorageType)
     */
    EmployeeStorage createEmployeeStorage(@NotNull ContainerDSLParser<Employee> customParser,
                                                 @NotNull ContainerDSLGenerator<Employee> customGenerator);

    /**
     * @see #createStorage(StorageType)
     */
    StoreStorage createStoreStorage(@NotNull ContainerDSLParser<Store> customParser,
                                           @NotNull ContainerDSLGenerator<Store> customGenerator);

    /**
     * @see #createStorage(StorageType)
     */
    StoreGrossProfitStorage createStoreGrossProfitStorage(
            @NotNull ContainerDSLParser<StoreGrossProfit> customParser,
            @NotNull ContainerDSLGenerator<StoreGrossProfit> customGenerator);

    /**
     * @see #createJunction()
     */
    Junction<Relation, RelationDTO> createJunction(@NotNull ContainerDSLParser<Relation> customParser,
                                                   @NotNull ContainerDSLGenerator<Relation> customGenerator);

    /**
     * @see #createInventoryJunction()
     */
    Junction<InventoryRelation, InventoryRelationDTO> createInventoryJunction(
            @NotNull ContainerDSLParser<InventoryRelation> customParser,
            @NotNull ContainerDSLGenerator<InventoryRelation> customGenerator);
}
