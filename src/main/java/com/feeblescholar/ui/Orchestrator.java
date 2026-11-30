package com.feeblescholar.ui;

import com.feeblescholar.accountdb.*;
import com.feeblescholar.accountdb.storage.*;
import com.feeblescholar.db.*;
import com.feeblescholar.db.entities.*;
import com.feeblescholar.db.storage.*;
import com.feeblescholar.filehandler.*;

import java.nio.file.Path;

public class Orchestrator {
    private final AccountDatabaseCommand accountDatabaseCommand;
    private final DatabaseCommand databaseCommand;

    public Orchestrator() {
        AbstractStorageFactory storageFactory = new DefaultStorageFactory();
        AbstractAccountStorageFactory accountStorageFactory = new DefaultAccountStorageFactory();
        AbstractFileHandlerFactory fileHandlerFactory = new FileHandlerFactory();
        AccountStorage accountStorage = accountStorageFactory.createAccountStorage();
        RoleStorage roleStorage = accountStorageFactory.createRoleStorage();
        JunctionCommand<RelationDTO> accountStoreJunction = storageFactory.createJunction();
        FileHandler fileHandler = fileHandlerFactory.createFileHandler(AbstractFileHandlerFactory.FileType.XML);
        accountDatabaseCommand = new AccountDatabaseFacade(accountStorage, roleStorage, accountStoreJunction, fileHandler);
        StorageCommand<StoreDTO> storeStorage = storageFactory.createStorage(AbstractStorageFactory.StorageType.STORE);
        StorageCommand<EmployeeDTO> employeeStorage = storageFactory.createStorage(AbstractStorageFactory.StorageType.EMPLOYEE);
        StorageCommand<ProductDTO> productStorage = storageFactory.createStorage(AbstractStorageFactory.StorageType.PRODUCT);
        JunctionCommand<RelationDTO> storeEmployeeJunction = storageFactory.createJunction();
        JunctionCommand<InventoryRelationDTO> inventoryJunction = storageFactory.createInventoryJunction();
        databaseCommand = new DatabaseFacade(storeStorage, employeeStorage, productStorage, storeEmployeeJunction, inventoryJunction, fileHandler);

    }

    public AccountDatabaseCommand getAccountDatabaseCommand() {
        return accountDatabaseCommand;
    }

    public boolean requiresFirstTimeSetup() {
        return !Path.of("").resolve("data").resolve("accounts.xml").toFile().exists();
    }

    public DatabaseCommand getDatabaseCommand() {
        return databaseCommand;
    }
}
