package com.feeblescholar.storemanager.ui;

import com.feeblescholar.storemanager.accountdb.AccountDatabaseCommand;
import com.feeblescholar.storemanager.accountdb.AccountDatabaseFacade;
import com.feeblescholar.storemanager.accountdb.entities.Role;
import com.feeblescholar.storemanager.accountdb.storage.AbstractAccountStorageFactory;
import com.feeblescholar.storemanager.accountdb.storage.AccountStorage;
import com.feeblescholar.storemanager.accountdb.storage.DefaultAccountStorageFactory;
import com.feeblescholar.storemanager.accountdb.storage.RoleStorage;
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

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.WindowConstants;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public class Orchestrator {
    private static final Path DATA_DIRECTORY = Path.of("").resolve("data");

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
        accountDatabaseCommand = new AccountDatabaseFacade(accountStorage, roleStorage, accountStoreJunction,
                fileHandler);
        StorageCommand<StoreDTO> storeStorage = storageFactory.createStorage(AbstractStorageFactory.StorageType.STORE);
        StorageCommand<EmployeeDTO> employeeStorage = storageFactory.createStorage(
                AbstractStorageFactory.StorageType.EMPLOYEE);
        StorageCommand<ProductDTO> productStorage = storageFactory.createStorage(
                AbstractStorageFactory.StorageType.PRODUCT);
        JunctionCommand<RelationDTO> storeEmployeeJunction = storageFactory.createJunction();
        JunctionCommand<InventoryRelationDTO> inventoryJunction = storageFactory.createInventoryJunction();
        StorageCommand<StoreGrossProfitDTO> storeGrossProfitStorage = storageFactory.createStorage(
                AbstractStorageFactory.StorageType.STORE_GROSS_PROFIT);
        databaseCommand = new DatabaseFacade(storeStorage, employeeStorage, productStorage, storeEmployeeJunction,
                inventoryJunction, storeGrossProfitStorage, fileHandler);

    }

    public AccountDatabaseCommand getAccountDatabaseCommand() {
        return accountDatabaseCommand;
    }

    public boolean requiresFirstTimeSetup() {
        return !DATA_DIRECTORY.resolve("accounts.xml").toFile().exists();
    }

    public DatabaseCommand getDatabaseCommand() {
        return databaseCommand;
    }

    public File getDataDirectory() {
        return DATA_DIRECTORY.toFile();
    }

    /**
     * Saves both databases, as account changes would be lost otherwise.
     */
    public void save() throws IOException {
        File directory = getDataDirectory();
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("Cannot create directory: " + directory);
        }
        databaseCommand.save(directory);
        accountDatabaseCommand.save(directory);
    }

    /**
     * Makes closing the window save both databases before exiting. If saving fails, the user can choose to exit
     * without saving or to keep the window open.
     */
    public void exitOnCloseWithSave(JFrame frame) {
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                try {
                    save();
                }
                catch (IOException e) {
                    if (JOptionPane.showConfirmDialog(frame, "Cannot save the database: " + e.getMessage()
                            + "\nExit without saving?", "Save", JOptionPane.YES_NO_OPTION,
                            JOptionPane.ERROR_MESSAGE) != JOptionPane.YES_OPTION) {
                        return;
                    }
                }
                System.exit(0);
            }
        });
    }

    /**
     * Loads both databases at startup and checks that the account database has an unlocked owner.
     * @throws IOException If a file is missing or cannot be read.
     * @throws AccountRules.RuleViolationException If the account database has no unlocked owner.
     */
    public void loadAll() throws IOException {
        accountDatabaseCommand.load(getDataDirectory());
        accountDatabaseCommand.validateStartup();
        databaseCommand.load(getDataDirectory());
    }

    /**
     * Only reloads the store database, as reloading the accounts would log out the current account.
     */
    public void reloadDatabase() throws IOException {
        databaseCommand.load(getDataDirectory());
    }

    /**
     * The DSL reserves these characters, so they have to be filtered before reaching the databases.
     */
    public static boolean containsReservedCharacters(String text) {
        return text.contains("#") || text.contains("|") || text.contains(":");
    }

    public boolean isOwner() {
        return accountDatabaseCommand.getCurrentRole().level() == Role.Level.OWNER;
    }

    public boolean isManagerOrOwner() {
        return accountDatabaseCommand.getCurrentRole().level() != Role.Level.EMPLOYEE;
    }

    public Role.Access accessTo(Role.View view) {
        return accountDatabaseCommand.getCurrentRole().permissions().getOrDefault(view, Role.Access.NONE);
    }

    /**
     * Owners can access every store, everyone else only the ones they are assigned to.
     */
    public List<StoreDTO> listAccessibleStores() {
        List<StoreDTO> stores = databaseCommand.listStores();
        if (isOwner()) {
            return stores;
        }
        List<String> assigned = accountDatabaseCommand.listCurrentAccountStores();
        return stores.stream().filter(s -> assigned.contains(s.id())).toList();
    }
}
