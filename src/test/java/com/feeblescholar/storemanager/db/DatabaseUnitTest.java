package com.feeblescholar.storemanager.db;

import com.feeblescholar.storemanager.db.DatabaseCommand;
import com.feeblescholar.storemanager.db.DatabaseFacade;
import com.feeblescholar.storemanager.db.entities.EmployeeDTO;
import com.feeblescholar.storemanager.db.entities.InventoryRelationDTO;
import com.feeblescholar.storemanager.db.entities.ProductDTO;
import com.feeblescholar.storemanager.db.entities.RelationDTO;
import com.feeblescholar.storemanager.db.entities.StoreDTO;
import com.feeblescholar.storemanager.db.entities.StoreGrossProfitDTO;
import com.feeblescholar.storemanager.db.storage.AbstractStorageFactory;
import com.feeblescholar.storemanager.db.storage.DefaultStorageFactory;
import com.feeblescholar.storemanager.db.storage.JunctionCommand;
import com.feeblescholar.storemanager.db.storage.StorageCommand;
import com.feeblescholar.storemanager.filehandler.AbstractFileHandlerFactory;
import com.feeblescholar.storemanager.filehandler.FileHandler;
import com.feeblescholar.storemanager.filehandler.FileHandlerFactory;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

public class DatabaseUnitTest {
    private DatabaseCommand db;
    private AbstractStorageFactory storageFactory;
    private StorageCommand<StoreDTO> storeStorage;
    private StorageCommand<EmployeeDTO> employeeStorage;
    private StorageCommand<ProductDTO> productStorage;
    private JunctionCommand<RelationDTO> storeEmployeeJunction;
    private JunctionCommand<InventoryRelationDTO> inventoryJunction;
    private StorageCommand<StoreGrossProfitDTO> storeGrossProfitStorage;
    private FileHandler fileHandler;

    @BeforeEach
    void setupDatabase() {
        /*
        *  Create the database facade with its default containers.
        */
        storageFactory = new DefaultStorageFactory();
        storeStorage = storageFactory.createStorage(AbstractStorageFactory.StorageType.STORE);
        employeeStorage = storageFactory.createStorage(AbstractStorageFactory.StorageType.EMPLOYEE);
        productStorage = storageFactory.createStorage(AbstractStorageFactory.StorageType.PRODUCT);
        storeEmployeeJunction = storageFactory.createJunction();
        inventoryJunction = storageFactory.createInventoryJunction();
        storeGrossProfitStorage = storageFactory.createStorage(AbstractStorageFactory.StorageType.STORE_GROSS_PROFIT);
        fileHandler = new FileHandlerFactory().createFileHandler(AbstractFileHandlerFactory.FileType.XML);
        db = new DatabaseFacade(storeStorage, employeeStorage, productStorage, storeEmployeeJunction, inventoryJunction, storeGrossProfitStorage, fileHandler);

        /*
        *  Fill it with test data. The storages generate the IDs on create, so the DTO ids are null here
        *  and the real DTOs are read back with list*() before linking.
        *  Disclaimer: The test data is LLM generated.
        */
        db.addStore(new StoreDTO(null, "Central", "1111 Budapest, Műegyetem rkp. 3."));
        db.addStore(new StoreDTO(null, "Westend", "1062 Budapest, Váci út 1-3."));
        db.addStore(new StoreDTO(null, "Debrecen", "4025 Debrecen, Piac utca 20."));

        db.addEmployee(new EmployeeDTO(null, "Kiss Anna", "Cashier", 450000, false, null,
                LocalDate.of(2022, 3, 1), null));
        db.addEmployee(new EmployeeDTO(null, "Nagy Péter", "Warehouse worker", 420000, true, "Under 25",
                LocalDate.of(2023, 9, 15), null));
        db.addEmployee(new EmployeeDTO(null, "Tóth Gábor", "Shift lead", 610000, false, null,
                LocalDate.of(2019, 6, 10), null));
        db.addEmployee(new EmployeeDTO(null, "Szabó Eszter", "Cashier", 440000, true, "Mother of four",
                LocalDate.of(2021, 1, 4), LocalDate.of(2024, 12, 31)));

        db.addProduct(new ProductDTO(null, "Milk 1L", "2.8% UHT milk", "Mizo", "Sole-Mizo Zrt.", 320.0, 449.0));
        db.addProduct(new ProductDTO(null, "Bread", "White bread, 500g", "Fornetti", "Fornetti Kft.", 410.0, 599.0));
        db.addProduct(new ProductDTO(null, "Coffee", "Ground coffee, 250g", "Tchibo", "Tchibo Budapest Kft.", 1890.0, 2690.0));
        db.addProduct(new ProductDTO(null, "Chocolate", "Milk chocolate, 100g", "Milka", "Mondelez Hungária Kft.", 390.0, 649.0));

        List<StoreDTO> stores = db.listStores();
        List<EmployeeDTO> employees = db.listEmployees();
        List<ProductDTO> products = db.listProducts();

        // Central: Anna, Gábor | Westend: Péter, Eszter | Debrecen: none
        db.linkEmployeeToStore(stores.getFirst(), employees.getFirst());
        db.linkEmployeeToStore(stores.getFirst(), employees.get(2));
        db.linkEmployeeToStore(stores.get(1), employees.get(1));
        db.linkEmployeeToStore(stores.get(1), employees.get(3));

        // Central: all products | Westend: milk, coffee | Debrecen: none
        for (ProductDTO product : products)
            db.addProductToStore(stores.getFirst(), product);
        db.addProductToStore(stores.get(1), products.getFirst());
        db.addProductToStore(stores.get(1), products.get(2));

        // Central milk gets actual inventory numbers, the rest stay at the defaults
        InventoryRelationDTO milk = db.getInventory(stores.getFirst(), products.getFirst());
        db.updateInventory(new InventoryRelationDTO(milk.id(), milk.uuid1(), milk.uuid2(), 24, 120, 310,
                LocalDate.of(2026, 11, 20), LocalDate.of(2026, 12, 4), 200));
    }

    @Test
    void storeDSLRoundTrip() {
        StorageCommand<StoreDTO> parsed = storageFactory.createStorage(AbstractStorageFactory.StorageType.STORE);
        parsed.fromDSL(storeStorage.toDSL());
        List<StoreDTO> actual = parsed.readAll();
        List<StoreDTO> expected = storeStorage.readAll();
        Assertions.assertEquals(expected, actual);
    }

    @Test
    void employeeDSLRoundTrip() {
        StorageCommand<EmployeeDTO> parsed = storageFactory.createStorage(AbstractStorageFactory.StorageType.EMPLOYEE);
        parsed.fromDSL(employeeStorage.toDSL());
        List<EmployeeDTO> actual = parsed.readAll();
        List<EmployeeDTO> expected = employeeStorage.readAll();
        Assertions.assertEquals(expected, actual);
    }

    @Test
    void productDSLRoundTrip() {
        StorageCommand<ProductDTO> parsed = storageFactory.createStorage(AbstractStorageFactory.StorageType.PRODUCT);
        parsed.fromDSL(productStorage.toDSL());
        List<ProductDTO> actual = parsed.readAll();
        List<ProductDTO> expected = productStorage.readAll();
        Assertions.assertEquals(expected, actual);
    }

    @Test
    void storeEmployeeDSLRoundTrip() {
        JunctionCommand<RelationDTO> parsed = storageFactory.createJunction();
        parsed.fromDSL(storeEmployeeJunction.toDSL());
        List<StoreDTO> stores = storeStorage.readAll();
        List<List<RelationDTO>> relationsActual = stores.stream().map(s -> parsed.getRelationsWithParent(s.id())).toList();
        List<List<RelationDTO>> relationsExpected = stores.stream().map(s -> storeEmployeeJunction.getRelationsWithParent(s.id())).toList();
        Assertions.assertEquals(relationsExpected, relationsActual);
    }

    @Test
    void inventoryDSLRoundTrip() {
        JunctionCommand<InventoryRelationDTO> parsed = storageFactory.createInventoryJunction();
        parsed.fromDSL(inventoryJunction.toDSL());
        List<StoreDTO> stores = storeStorage.readAll();
        List<List<InventoryRelationDTO>> relationsActual = stores.stream().map(s -> parsed.getRelationsWithParent(s.id())).toList();
        List<List<InventoryRelationDTO>> relationsExpected = stores.stream().map(s -> inventoryJunction.getRelationsWithParent(s.id())).toList();
        Assertions.assertEquals(relationsExpected, relationsActual);
    }

    @Test
    void revenueIsCorrect() {
        ProductDTO milk = productStorage.readAll().getFirst();
        InventoryRelationDTO central = inventoryJunction.getRelationsWithChild(milk.id()).getFirst();
        List<Double> expected = List.of(central.itemsSold() * (milk.sellingPrice() - milk.purchasePrice()), 0.0, 0.0);
        Assertions.assertEquals(expected, storeGrossProfitStorage.readAll().stream().map(StoreGrossProfitDTO::grossProfit).toList());
    }

    @Test
    void revenueRoundTrip() {
        StorageCommand<StoreGrossProfitDTO> parsed = storageFactory.createStorage(AbstractStorageFactory.StorageType.STORE_GROSS_PROFIT);
        parsed.fromDSL(storeGrossProfitStorage.toDSL());
        List<StoreGrossProfitDTO> actual = parsed.readAll();
        List<StoreGrossProfitDTO> expected = storeGrossProfitStorage.readAll();
        Assertions.assertEquals(expected, actual);
    }
}
