package com.feeblescholar.db;

import com.feeblescholar.db.entities.EmployeeDTO;
import com.feeblescholar.db.entities.InventoryRelation;
import com.feeblescholar.db.entities.InventoryRelationDTO;
import com.feeblescholar.db.entities.ProductDTO;
import com.feeblescholar.db.entities.RelationDTO;
import com.feeblescholar.db.entities.RelationalDTO;
import com.feeblescholar.db.entities.StoreDTO;
import com.feeblescholar.db.entities.StoreGrossProfitDTO;
import com.feeblescholar.db.storage.JunctionCommand;
import com.feeblescholar.db.storage.StorageCommand;
import com.feeblescholar.filehandler.FileHandler;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;


public class DatabaseFacade implements DatabaseCommand {
    private static final String STORE_FILE = "store";
    private static final String EMPLOYEE_FILE = "employee";
    private static final String PRODUCT_FILE = "product";
    private static final String STORE_EMPLOYEE_FILE = "store_employee";
    private static final String INVENTORY_FILE = "inventory";
    private static final String STORE_GROSS_PROFIT_FILE = "store_gross_profit";

    StorageCommand<StoreDTO> storeStorage;
    StorageCommand<EmployeeDTO> employeeStorage;
    StorageCommand<ProductDTO> productStorage;
    JunctionCommand<RelationDTO> storeEmployeeJunction;
    JunctionCommand<InventoryRelationDTO> inventoryJunction;
    StorageCommand<StoreGrossProfitDTO> storeGrossProfitStorage;
    FileHandler fileHandler;

    private void validateStoreEmployeeRelation(@NotNull RelationalDTO relation) throws NoSuchEntityException {
        try {
            storeStorage.read(relation.uuid1());
            employeeStorage.read(relation.uuid2());
        }
        catch (NoSuchElementException e) {
            throw new NoSuchEntityException(
                    "Relation cannot be resolved: No such store or employee with the given ID.");
        }
    }

    private void validateStoreProductRelation(@NotNull RelationalDTO relation) throws NoSuchEntityException {
        try {
            storeStorage.read(relation.uuid1());
            productStorage.read(relation.uuid2());
        }
        catch (NoSuchElementException e) {
            throw new NoSuchEntityException("Relation cannot be resolved: No such store or product with the given ID.");
        }
    }


    public DatabaseFacade(@NotNull StorageCommand<StoreDTO> storeStorage,
                          @NotNull StorageCommand<EmployeeDTO> employeeStorage,
                          @NotNull StorageCommand<ProductDTO> productStorage,
                          @NotNull JunctionCommand<RelationDTO> storeEmployeeJunction,
                          @NotNull JunctionCommand<InventoryRelationDTO> inventoryJunction,
                          @NotNull StorageCommand<StoreGrossProfitDTO> storeGrossProfitStorage,
                          @NotNull FileHandler fileHandler) {
        this.storeStorage = storeStorage;
        this.employeeStorage = employeeStorage;
        this.productStorage = productStorage;
        this.storeEmployeeJunction = storeEmployeeJunction;
        this.inventoryJunction = inventoryJunction;
        this.storeGrossProfitStorage = storeGrossProfitStorage;
        this.fileHandler = fileHandler;
    }

    private void replaceContents(@NotNull String stores, @NotNull String employees, @NotNull String products,
                                 @NotNull String storeEmployees, @NotNull String inventory,
                                 @NotNull String storeGrossProfits) {
        storeStorage.fromDSL(stores);
        employeeStorage.fromDSL(employees);
        productStorage.fromDSL(products);
        storeEmployeeJunction.fromDSL(storeEmployees);
        inventoryJunction.fromDSL(inventory);
        storeGrossProfitStorage.fromDSL(storeGrossProfits);
    }

    @Override
    public void load(@NotNull File directory) throws IOException {
        String stores = fileHandler.readFromDirectory(directory, STORE_FILE);
        String employees = fileHandler.readFromDirectory(directory, EMPLOYEE_FILE);
        String products = fileHandler.readFromDirectory(directory, PRODUCT_FILE);
        String storeEmployees = fileHandler.readFromDirectory(directory, STORE_EMPLOYEE_FILE);
        String inventory = fileHandler.readFromDirectory(directory, INVENTORY_FILE);
        String storeGrossProfits = fileHandler.readFromDirectory(directory, STORE_GROSS_PROFIT_FILE);

        // A parser can still fail halfway through (e.g. on a hand-edited file), so the old contents are restored.
        String[] backup = {storeStorage.toDSL(), employeeStorage.toDSL(), productStorage.toDSL(),
                storeEmployeeJunction.toDSL(), inventoryJunction.toDSL(), storeGrossProfitStorage.toDSL()};
        try {
            replaceContents(stores, employees, products, storeEmployees, inventory, storeGrossProfits);
        }
        catch (RuntimeException e) {
            replaceContents(backup[0], backup[1], backup[2], backup[3], backup[4], backup[5]);
            throw new IOException("Invalid data in " + directory + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void save(@NotNull File directory) throws IOException {
        fileHandler.writeToDirectory(directory, STORE_FILE, storeStorage.toDSL());
        fileHandler.writeToDirectory(directory, EMPLOYEE_FILE, employeeStorage.toDSL());
        fileHandler.writeToDirectory(directory, PRODUCT_FILE, productStorage.toDSL());
        fileHandler.writeToDirectory(directory, STORE_EMPLOYEE_FILE, storeEmployeeJunction.toDSL());
        fileHandler.writeToDirectory(directory, INVENTORY_FILE, inventoryJunction.toDSL());
        fileHandler.writeToDirectory(directory, STORE_GROSS_PROFIT_FILE, storeGrossProfitStorage.toDSL());
    }

    /**
     * Recalculates the gross profit of the store as the sum of <i>items sold * (selling price - purchase price)</i>
     * over its inventory, creating its entry on the first calculation. Called whenever the inventory or a price
     * changes.
     */
    private void recalculateGrossProfit(@NotNull String storeID) {
        double grossProfit = inventoryJunction.getRelationsWithParent(storeID).stream()
                .mapToDouble(r -> {
                    ProductDTO product = productStorage.read(r.uuid2());
                    return r.itemsSold() * (product.sellingPrice() - product.purchasePrice());
                })
                .sum();
        storeGrossProfitStorage.readAll().stream().filter(p -> p.storeID().equals(storeID)).findFirst()
                .ifPresentOrElse(
                        p -> storeGrossProfitStorage.update(p.id(),
                                new StoreGrossProfitDTO(p.id(), storeID, grossProfit)),
                        () -> storeGrossProfitStorage.create(new StoreGrossProfitDTO(null, storeID, grossProfit)));
    }

    /**
     * @return The IDs of the stores that have the product in their inventory.
     */
    private List<String> storesWithProduct(@NotNull String productID) {
        return inventoryJunction.getRelationsWithChild(productID).stream().map(InventoryRelationDTO::uuid1).toList();
    }

    @Override
    public void addStore(@NotNull StoreDTO storeDTO) {
        storeStorage.create(storeDTO);
        // The storage generates the ID, so the new store is found as the one without a gross profit
        List<String> withGrossProfit = storeGrossProfitStorage.readAll().stream().map(StoreGrossProfitDTO::storeID)
                .toList();
        storeStorage.readAll().stream().map(StoreDTO::id).filter(id -> !withGrossProfit.contains(id))
                .forEach(this::recalculateGrossProfit);
    }

    @Override
    public void addEmployee(@NotNull EmployeeDTO employeeDTO) {
        employeeStorage.create(employeeDTO);
    }

    @Override
    public void addProduct(@NotNull ProductDTO productDTO) {
        productStorage.create(productDTO);
    }

    @Override
    public List<StoreDTO> listStores() {
        return storeStorage.readAll();
    }

    @Override
    public List<EmployeeDTO> listEmployees() {
        return employeeStorage.readAll();
    }

    @Override
    public List<EmployeeDTO> listStoreEmployees(@NotNull StoreDTO storeDTO) throws NoSuchEntityException {
        List<RelationDTO> relations = storeEmployeeJunction.getRelationsWithParent(storeDTO.id());
        return relations.stream().map(r -> employeeStorage.read(r.uuid2()))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    @Override
    public List<ProductDTO> listProducts() {
        return productStorage.readAll();
    }

    @Override
    public List<ProductDTO> listStoreProducts(@NotNull StoreDTO storeDTO) throws NoSuchEntityException {
        List<InventoryRelationDTO> relations = inventoryJunction.getRelationsWithParent(storeDTO.id());
        return relations.stream().map(r -> productStorage.read(r.uuid2()))
                .collect(Collectors.toCollection(ArrayList::new));
    }

    @Override
    public void linkEmployeeToStore(@NotNull StoreDTO storeDTO,
                                    @NotNull EmployeeDTO employeeDTO) throws NoSuchEntityException {
        final RelationDTO relation = new RelationDTO(null, storeDTO.id(), employeeDTO.id());
        validateStoreEmployeeRelation(relation);
        storeEmployeeJunction.addRelation(relation);
    }

    @Override
    public void unlinkEmployeeFromStore(@NotNull StoreDTO storeDTO,
                                        @NotNull EmployeeDTO employeeDTO) throws NoSuchEntityException {
        final RelationDTO relation = new RelationDTO(null, storeDTO.id(), employeeDTO.id());
        validateStoreEmployeeRelation(relation);
        storeEmployeeJunction.removeRelation(relation.uuid1(), relation.uuid2());
    }

    @Override
    public void addProductToStore(@NotNull StoreDTO storeDTO,
                                  @NotNull ProductDTO productDTO) throws NoSuchEntityException {
        final InventoryRelationDTO inventory = new InventoryRelation(storeDTO.id(), productDTO.id()).toDTO();
        validateStoreProductRelation(inventory);
        inventoryJunction.addRelation(inventory);
        recalculateGrossProfit(storeDTO.id());
    }

    @Override
    public void removeProductFromStore(@NotNull StoreDTO storeDTO,
                                       @NotNull ProductDTO productDTO) throws NoSuchEntityException {
        final RelationDTO relation = new RelationDTO(null, storeDTO.id(), productDTO.id());
        validateStoreProductRelation(relation);
        inventoryJunction.removeRelation(relation.uuid1(), relation.uuid2());
        recalculateGrossProfit(storeDTO.id());
    }

    @Override
    public InventoryRelationDTO getInventory(@NotNull StoreDTO storeDTO,
                                             @NotNull ProductDTO productDTO) throws NoSuchEntityException {
        validateStoreProductRelation(new RelationDTO(null, storeDTO.id(), productDTO.id()));
        try {
            return inventoryJunction.getRelation(storeDTO.id(), productDTO.id());
        }
        catch (NoSuchElementException e) {
            throw new NoSuchEntityException("Product is not in the given store.");
        }
    }

    @Override
    public List<InventoryRelationDTO> listStoreInventory(@NotNull StoreDTO storeDTO) {
        return inventoryJunction.getRelationsWithParent(storeDTO.id());
    }

    @Override
    public void updateInventory(@NotNull InventoryRelationDTO inventoryDTO) throws NoSuchEntityException {
        validateStoreProductRelation(inventoryDTO);
        try {
            inventoryJunction.updateRelation(inventoryDTO);
        }
        catch (NoSuchElementException e) {
            throw new NoSuchEntityException("Product is not in the given store.");
        }
        recalculateGrossProfit(inventoryDTO.uuid1());
    }

    @Override
    public void updateStore(@NotNull StoreDTO storeDTO) throws NoSuchEntityException {
        try {
            storeStorage.update(storeDTO.id(), storeDTO);
        }
        catch (NoSuchElementException e) {
            throw new NoSuchEntityException("Store does not exist with the given ID.");
        }
    }

    @Override
    public void updateEmployee(@NotNull EmployeeDTO employeeDTO) throws NoSuchEntityException {
        try {
            employeeStorage.update(employeeDTO.id(), employeeDTO);
        }
        catch (NoSuchElementException e) {
            throw new NoSuchEntityException("Employee does not exist with the given ID.");
        }
    }

    @Override
    public void updateProduct(@NotNull ProductDTO productDTO) throws NoSuchEntityException {
        try {
            productStorage.update(productDTO.id(), productDTO);
        }
        catch (NoSuchElementException e) {
            throw new NoSuchEntityException("Product does not exist with the given ID.");
        }
        storesWithProduct(productDTO.id()).forEach(this::recalculateGrossProfit);
    }

    @Override
    public void removeStore(@NotNull StoreDTO storeDTO) throws NoSuchEntityException {
        try {
            storeStorage.delete(storeDTO.id());
        }
        catch (NoSuchElementException e) {
            throw new NoSuchEntityException("Store does not exist with the given ID.");
        }
        storeEmployeeJunction.removeAllChildren(storeDTO.id());
        inventoryJunction.removeAllChildren(storeDTO.id());
        storeGrossProfitStorage.readAll().stream().filter(p -> storeDTO.id().equals(p.storeID()))
                .forEach(p -> storeGrossProfitStorage.delete(p.id()));
    }

    @Override
    public void removeEmployee(@NotNull EmployeeDTO employeeDTO) throws NoSuchEntityException {
        try {
            employeeStorage.delete(employeeDTO.id());
        }
        catch (NoSuchElementException e) {
            throw new NoSuchEntityException("Employee does not exist with the given ID.");
        }
        storeEmployeeJunction.removeIfHasChild(employeeDTO.id());
    }

    @Override
    public void removeProduct(@NotNull ProductDTO productDTO) throws NoSuchEntityException {
        // Collected before the inventory is cleaned up, as the relations are needed to know the affected stores
        List<String> affectedStores = storesWithProduct(productDTO.id());
        try {
            productStorage.delete(productDTO.id());
        }
        catch (NoSuchElementException e) {
            throw new NoSuchEntityException("Product does not exist with the given ID.");
        }
        inventoryJunction.removeIfHasChild(productDTO.id());
        affectedStores.forEach(this::recalculateGrossProfit);
    }

    @Override
    public List<StoreGrossProfitDTO> listStoreGrossProfits() {
        return storeGrossProfitStorage.readAll();
    }
}
