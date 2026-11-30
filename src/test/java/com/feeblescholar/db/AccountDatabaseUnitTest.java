package com.feeblescholar.db;

import com.feeblescholar.accountdb.AccountDatabaseCommand;
import com.feeblescholar.accountdb.AccountDatabaseFacade;
import com.feeblescholar.accountdb.AccountRules;
import com.feeblescholar.accountdb.entities.AccountDTO;
import com.feeblescholar.accountdb.entities.Role;
import com.feeblescholar.accountdb.entities.RoleDTO;
import com.feeblescholar.accountdb.storage.AbstractAccountStorageFactory;
import com.feeblescholar.accountdb.storage.AccountStorage;
import com.feeblescholar.accountdb.storage.DefaultAccountStorageFactory;
import com.feeblescholar.accountdb.storage.RoleStorage;
import com.feeblescholar.db.entities.RelationDTO;
import com.feeblescholar.db.entities.StoreDTO;
import com.feeblescholar.db.storage.AbstractStorageFactory;
import com.feeblescholar.db.storage.DefaultStorageFactory;
import com.feeblescholar.db.storage.JunctionCommand;
import com.feeblescholar.filehandler.AbstractFileHandlerFactory;
import com.feeblescholar.filehandler.FileHandler;
import com.feeblescholar.filehandler.FileHandlerFactory;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class AccountDatabaseUnitTest {
    private FileHandler fileHandler;
    private AccountDatabaseFacade accountDatabaseFacade;
    private List<StoreDTO> stores;

    @BeforeEach
    void setupAccountDatabase() {
        AbstractAccountStorageFactory accountStorageFactory = new DefaultAccountStorageFactory();
        AbstractStorageFactory storageFactory = new DefaultStorageFactory();
        AccountStorage accountStorage = accountStorageFactory.createAccountStorage();
        RoleStorage roleStorage = accountStorageFactory.createRoleStorage();
        JunctionCommand<RelationDTO> accountStoreJunction = storageFactory.createJunction();
        fileHandler = new FileHandlerFactory().createFileHandler(AbstractFileHandlerFactory.FileType.XML);
        accountDatabaseFacade = new AccountDatabaseFacade(accountStorage, roleStorage, accountStoreJunction, fileHandler);

        /*
        *  Fill it with test data. The account database does not know the stores, so they only exist as DTOs with
        *  fixed IDs. Everything is created by the first owner, who is logged out at the end.
        *  Disclaimer: The test data is LLM generated.
        */
        stores = List.of(
                new StoreDTO("store-central", "Central", "1111 Budapest, Műegyetem rkp. 3."),
                new StoreDTO("store-westend", "Westend", "1062 Budapest, Váci út 1-3."),
                new StoreDTO("store-debrecen", "Debrecen", "4025 Debrecen, Piac utca 20."));

        accountDatabaseFacade.createFirstOwner("admin", "admin123");
        accountDatabaseFacade.login("admin", "admin123");

        Map<Role.View, Role.Access> cashier = new EnumMap<>(Role.View.class);
        cashier.put(Role.View.STORES, Role.Access.READ);
        cashier.put(Role.View.STORE_PRODUCTS, Role.Access.READ);
        cashier.put(Role.View.STORE_INVENTORY, Role.Access.WRITE);
        Map<Role.View, Role.Access> stocker = new EnumMap<>(Role.View.class);
        stocker.put(Role.View.PRODUCTS, Role.Access.READ);
        stocker.put(Role.View.STORE_PRODUCTS, Role.Access.WRITE);
        stocker.put(Role.View.STORE_INVENTORY, Role.Access.WRITE);
        accountDatabaseFacade.addRole(new RoleDTO(null, "Cashier", Role.Level.EMPLOYEE, cashier));
        accountDatabaseFacade.addRole(new RoleDTO(null, "Stocker", Role.Level.EMPLOYEE, stocker));
        // Built-in roles come first, so the custom ones are at index 2 and 3
        List<RoleDTO> roles = accountDatabaseFacade.listRoles();
        String cashierID = roles.get(2).id();
        String stockerID = roles.get(3).id();

        accountDatabaseFacade.addAccount(new AccountDTO(null, "former.owner", "retired", true, Role.OWNER_ID));
        accountDatabaseFacade.addAccount(new AccountDTO(null, "toth.gabor", "manager1", false, Role.MANAGER_ID));
        accountDatabaseFacade.addAccount(new AccountDTO(null, "szabo.eszter", "manager2", true, Role.MANAGER_ID));
        accountDatabaseFacade.addAccount(new AccountDTO(null, "kiss.anna", "cashier1", false, cashierID));
        accountDatabaseFacade.addAccount(new AccountDTO(null, "nagy.peter", "stocker1", false, stockerID));
        accountDatabaseFacade.addAccount(new AccountDTO(null, "kovacs.lili", "cashier2", true, cashierID));
        accountDatabaseFacade.addAccount(new AccountDTO(null, "varga.bence", "stocker2", false, stockerID));

        // Gábor manages Central and Westend, Eszter (locked) manages Debrecen, so Debrecen has no active manager
        accountDatabaseFacade.assignAccountToStore(stores.getFirst(), accountStorage.readByUsername("toth.gabor"));
        accountDatabaseFacade.assignAccountToStore(stores.get(1), accountStorage.readByUsername("toth.gabor"));
        accountDatabaseFacade.assignAccountToStore(stores.get(2), accountStorage.readByUsername("szabo.eszter"));
        // Central: Anna, Bence | Westend: Péter, Lili (locked), Bence
        accountDatabaseFacade.assignAccountToStore(stores.getFirst(), accountStorage.readByUsername("kiss.anna"));
        accountDatabaseFacade.assignAccountToStore(stores.getFirst(), accountStorage.readByUsername("varga.bence"));
        accountDatabaseFacade.assignAccountToStore(stores.get(1), accountStorage.readByUsername("nagy.peter"));
        accountDatabaseFacade.assignAccountToStore(stores.get(1), accountStorage.readByUsername("kovacs.lili"));
        accountDatabaseFacade.assignAccountToStore(stores.get(1), accountStorage.readByUsername("varga.bence"));

        accountDatabaseFacade.logout();
    }

    @Test
    void operationsRequireAuthentication() {
        Assertions.assertThrows(IllegalStateException.class, () -> {
            accountDatabaseFacade.listAccounts();
        });
    }

    @Test
    void loginDeniedOnIncorrectPassword() {
        Assertions.assertThrows(AccountDatabaseCommand.AuthenticationException.class, () -> {
            accountDatabaseFacade.login("admin", "2");
        });
    }

    @Test
    void loginDeniedOnLockedAccount() {
        Assertions.assertThrows(AccountDatabaseCommand.AuthenticationException.class, () -> {
            accountDatabaseFacade.login("former.owner", "retired");
        });
    }

    @Test
    void cannotLoginTwice() {
        accountDatabaseFacade.login("admin", "admin123");
        Assertions.assertThrows(AccountDatabaseCommand.AuthenticationException.class, () -> {
            accountDatabaseFacade.login("toth.gabor", "manager1");
        });
        accountDatabaseFacade.logout();
    }


    @Test
    void loginStateIsCorrect() {
        Assertions.assertFalse(accountDatabaseFacade.isLoggedIn());
        accountDatabaseFacade.login("admin", "admin123");
        Assertions.assertEquals("admin", accountDatabaseFacade.getCurrentAccount().username());
        Assertions.assertEquals(Role.OWNER_ID, accountDatabaseFacade.getCurrentRole().id());
        Assertions.assertEquals(Role.owner().getLevel(), accountDatabaseFacade.getCurrentRole().level());
        Assertions.assertTrue(accountDatabaseFacade.isLoggedIn());
        accountDatabaseFacade.logout();
        Assertions.assertFalse(accountDatabaseFacade.isLoggedIn());
        accountDatabaseFacade.login("toth.gabor", "manager1");
        Assertions.assertTrue(accountDatabaseFacade.isLoggedIn());
        Assertions.assertEquals("toth.gabor", accountDatabaseFacade.getCurrentAccount().username());
        Assertions.assertEquals(Role.MANAGER_ID, accountDatabaseFacade.getCurrentRole().id());
        Assertions.assertEquals(Role.manager().getLevel(), accountDatabaseFacade.getCurrentRole().level());
    }

    @Test
    void employeeCannotReadAccountDatabase() {
        accountDatabaseFacade.login("kiss.anna", "cashier1");
        Assertions.assertThrows(AccountRules.PermissionDeniedException.class, () -> {
           accountDatabaseFacade.listAccounts();
        });
    }

    @Test
    void employeeCanGetItsOwnRoles() {
        accountDatabaseFacade.login("kiss.anna", "cashier1");
        RoleDTO selfRole = accountDatabaseFacade.getCurrentRole(); // this shouldn't throw
        Assertions.assertEquals(Role.Level.EMPLOYEE, selfRole.level());
    }

    @Test
    void selfLockIsNotAllowed() {
        accountDatabaseFacade.login("admin", "admin123");
        AccountDTO accountDTO = accountDatabaseFacade.getCurrentAccount();
        Assertions.assertThrows(AccountRules.RuleViolationException.class, () -> {
            accountDatabaseFacade.updateAccount(new AccountDTO(accountDTO.id(), accountDTO.username(), accountDTO.password(), true, accountDTO.roleID()));
        });
    }

    @Test
    void lockingOthersIsAllowed() {
        accountDatabaseFacade.login("admin", "admin123");
        AccountDTO accountDTO = accountDatabaseFacade.listAccounts().stream().filter(a -> a.username().equals("toth.gabor")).findFirst().orElseThrow();
        accountDatabaseFacade.updateAccount(new AccountDTO(accountDTO.id(), accountDTO.username(), accountDTO.password(), true, accountDTO.roleID()));
        Assertions.assertThrows(AccountDatabaseCommand.AuthenticationException.class, () -> {
            accountDatabaseFacade.logout();
            accountDatabaseFacade.login("toth.gabor", "manager1");
        });
    }

    @Test
    void editingLocksForOthersMorePrivilegedIsNotAllowed() {
        accountDatabaseFacade.login("toth.gabor", "manager1");
        AccountDTO accountDTO = accountDatabaseFacade.listAccounts().stream().filter(a -> a.username().equals("former.owner")).findFirst().orElseThrow();
        Assertions.assertThrows(AccountRules.PermissionDeniedException.class, () -> {
            accountDatabaseFacade.updateAccount(new AccountDTO(accountDTO.id(), accountDTO.username(), accountDTO.password(), false, accountDTO.roleID()));
        });
    }

    @Test
    void managersCannotEditLockOnOtherManagers() {
        accountDatabaseFacade.login("toth.gabor", "manager1");
        AccountDTO accountDTO = accountDatabaseFacade.listAccounts().stream().filter(a -> a.username().equals("szabo.eszter")).findFirst().orElseThrow();
        Assertions.assertThrows(AccountRules.PermissionDeniedException.class, () -> {
            accountDatabaseFacade.updateAccount(new AccountDTO(accountDTO.id(), accountDTO.username(), accountDTO.password(), false, accountDTO.roleID()));
        });
    }

    @Test
    void ownerSelfDemoteIsNotAllowed() {
        accountDatabaseFacade.login("admin", "admin123");
        AccountDTO accountDTO = accountDatabaseFacade.getCurrentAccount();
        Assertions.assertThrows(AccountRules.RuleViolationException.class, () -> {
            accountDatabaseFacade.updateAccount(new AccountDTO(accountDTO.id(), accountDTO.username(), accountDTO.password(), false, Role.MANAGER_ID));
        });
    }

    @Test
    void managerSelfDemoteIsNotAllowed() {
        accountDatabaseFacade.login("toth.gabor", "manager1");
        AccountDTO accountDTO = accountDatabaseFacade.getCurrentAccount();
        Assertions.assertThrows(AccountRules.RuleViolationException.class, () -> {
            accountDatabaseFacade.updateAccount(new AccountDTO(accountDTO.id(), accountDTO.username(), accountDTO.password(), false, accountDatabaseFacade.listRoles().get(2).id()));
        });
    }

    @Test
    void managerSelfPromoteIsNotAllowed() {
        accountDatabaseFacade.login("toth.gabor", "manager1");
        AccountDTO accountDTO = accountDatabaseFacade.getCurrentAccount();
        Assertions.assertThrows(AccountRules.RuleViolationException.class, () -> {
            accountDatabaseFacade.updateAccount(new AccountDTO(accountDTO.id(), accountDTO.username(), accountDTO.password(), false, Role.OWNER_ID));
        });
    }

    @Test
    void managerCanOnlyUpdateRolesOfEmployeesTheyManage() {
        accountDatabaseFacade.login("admin", "admin123");
        accountDatabaseFacade.unassignAccountFromStore(stores.getFirst(), accountDatabaseFacade.listAccounts().stream().filter(a -> a.username().equals("toth.gabor")).findFirst().orElseThrow());
        AccountDTO accountDTO = accountDatabaseFacade.listAccounts().stream().filter(a -> a.username().equals("kiss.anna")).findFirst().orElseThrow();
        RoleDTO roleDTO = accountDatabaseFacade.listRoles().stream().filter(r -> r.name().equals("Stocker")).findFirst().orElseThrow();
        accountDatabaseFacade.logout();
        accountDatabaseFacade.login("toth.gabor", "manager1");
        Assertions.assertThrows(AccountRules.PermissionDeniedException.class, () -> {
            accountDatabaseFacade.updateAccount(new AccountDTO(accountDTO.id(), accountDTO.username(), accountDTO.password(), false, roleDTO.id()));
        });
    }

    @Test
    void managerCanOnlyUpdateEmployeesTheyManage() {
        accountDatabaseFacade.login("admin", "admin123");
        accountDatabaseFacade.unassignAccountFromStore(stores.getFirst(), accountDatabaseFacade.listAccounts().stream().filter(a -> a.username().equals("toth.gabor")).findFirst().orElseThrow());
        AccountDTO accountDTO = accountDatabaseFacade.listAccounts().stream().filter(a -> a.username().equals("kiss.anna")).findFirst().orElseThrow();
        accountDatabaseFacade.logout();
        accountDatabaseFacade.login("toth.gabor", "manager1");
        Assertions.assertThrows(AccountRules.PermissionDeniedException.class, () -> {
            accountDatabaseFacade.updateAccount(new AccountDTO(accountDTO.id(), accountDTO.username(), accountDTO.password(), true, accountDTO.roleID()));
        });
    }

    @Test
    void usernamesAreImmutable() {
        accountDatabaseFacade.login("admin", "admin123");
        AccountDTO accountDTO = accountDatabaseFacade.getCurrentAccount();
        accountDatabaseFacade.updateAccount(new AccountDTO(accountDTO.id(), "admin2", accountDTO.password(), false, accountDTO.roleID()));
        Assertions.assertEquals("admin", accountDatabaseFacade.getCurrentAccount().username());
    }

    @Test
    void passwordIsUpdated() {
        accountDatabaseFacade.login("admin", "admin123");
        AccountDTO accountDTO = accountDatabaseFacade.getCurrentAccount();
        accountDatabaseFacade.updateAccount(new AccountDTO(accountDTO.id(), accountDTO.username(), "admin2", false, accountDTO.roleID()));
        accountDatabaseFacade.logout();
        Assertions.assertThrows(AccountDatabaseCommand.AuthenticationException.class, () -> {
            accountDatabaseFacade.login("admin", "admin123");
        });
        accountDatabaseFacade.login("admin", "admin2"); // this shouldn't throw
    }

    @Test
    void managerCantUpdateOwnerPassword() {
        accountDatabaseFacade.login("toth.gabor", "manager1");
        AccountDTO accountDTO = accountDatabaseFacade.listAccounts().stream().filter(a -> a.username().equals("admin")).findFirst().orElseThrow();
        Assertions.assertThrows(AccountRules.PermissionDeniedException.class, () -> {
            accountDatabaseFacade.updateAccount(new AccountDTO(accountDTO.id(), accountDTO.username(), "admin2", false, accountDTO.roleID()));
        });
    }

    @Test
    void lockedManagerCountsAsNone() {
        accountDatabaseFacade.login("admin", "admin123");
        List<StoreDTO> storesWithOutManagers = accountDatabaseFacade.listStoresWithoutManager(stores);
        Assertions.assertEquals(1, storesWithOutManagers.size());
        Assertions.assertEquals("Debrecen", storesWithOutManagers.getFirst().name());
        AccountDTO accountDTO = accountDatabaseFacade.listAccounts().stream().filter(a -> a.username().equals("szabo.eszter")).findFirst().orElseThrow();
        accountDatabaseFacade.updateAccount(new AccountDTO(accountDTO.id(), accountDTO.username(), accountDTO.password(), false, accountDTO.roleID()));
        storesWithOutManagers = accountDatabaseFacade.listStoresWithoutManager(stores);
        Assertions.assertEquals(0, storesWithOutManagers.size());
    }

    @Test
    void cannotAssignNonExistentRoles() {
        accountDatabaseFacade.login("admin", "admin123");
        AccountDTO accountDTO = accountDatabaseFacade.listAccounts().stream().filter(a -> a.username().equals("varga.bence")).findFirst().orElseThrow();
        Assertions.assertThrows(AccountDatabaseCommand.NoSuchEntityException.class, () -> {
            accountDatabaseFacade.updateAccount(new AccountDTO(accountDTO.id(), accountDTO.username(), accountDTO.password(), false, "almafa"));
        });
    }

    @Test
    void cannotUpdateNonExistentAccount() {
        accountDatabaseFacade.login("admin", "admin123");
        Assertions.assertThrows(AccountDatabaseCommand.NoSuchEntityException.class, () -> {
            accountDatabaseFacade.updateAccount(new AccountDTO("-!", "l", "a", false, "almafa"));
        });
    }

    @Test
    void cannotUpdateOthersPasswords() {
        accountDatabaseFacade.login("admin", "admin123");
        AccountDTO accountDTO = accountDatabaseFacade.listAccounts().stream().filter(a -> a.username().equals("varga.bence")).findFirst().orElseThrow();
        Assertions.assertThrows(AccountRules.PermissionDeniedException.class, () -> {
            accountDatabaseFacade.updateAccount(new AccountDTO(accountDTO.id(), accountDTO.username(), "a", accountDTO.locked(), accountDTO.roleID()));
        });
    }

    @Test
    void usernamesMustBeUnique() {
        accountDatabaseFacade.login("admin", "admin123");
        AccountDTO accountDTO = new AccountDTO(null, "admin", "a", false, Role.owner().getID());
        Assertions.assertThrows(IllegalStateException.class, () -> {
            accountDatabaseFacade.addAccount(accountDTO);
        });
    }

    @Test
    void assignAccountToStore() {
        accountDatabaseFacade.login("admin", "admin123");
        StoreDTO storeDTO = stores.get(2);
        AccountDTO accountDTO = accountDatabaseFacade.listAccounts().stream().filter(a -> a.username().equals("kiss.anna")).findFirst().orElseThrow();
        accountDatabaseFacade.unassignAccountFromStore(stores.getFirst(), accountDTO);
        accountDatabaseFacade.updateAccount(new AccountDTO(accountDTO.id(), accountDTO.username(), accountDTO.password(), false, Role.MANAGER_ID));
        accountDatabaseFacade.assignAccountToStore(storeDTO, accountDTO);
        Assertions.assertEquals(0, accountDatabaseFacade.listStoresWithoutManager(stores).size());
        Assertions.assertEquals(storeDTO.id(), accountDatabaseFacade.listAccountStores(accountDTO).getFirst());
    }

    @Test
    void assignedToMultipleStores() {
        accountDatabaseFacade.login("varga.bence", "stocker2");
        List<String> store = accountDatabaseFacade.listCurrentAccountStores();
        Assertions.assertEquals(stores.getFirst().id(), store.getFirst());
        Assertions.assertEquals(stores.get(1).id(), store.getLast());
    }

    @Test
    void removeAccount() {
        accountDatabaseFacade.login("admin", "admin123");
        AccountDTO accountDTO = accountDatabaseFacade.listAccounts().stream().filter(a -> a.username().equals("kiss.anna")).findFirst().orElseThrow();
        accountDatabaseFacade.removeAccount(accountDTO);
        Assertions.assertTrue(() -> accountDatabaseFacade.listAccounts().stream().noneMatch(a -> a.username().equals("kiss.anna")));
    }

    @Test
    void unassignAllFromStore() {
        accountDatabaseFacade.login("admin", "admin123");
        accountDatabaseFacade.unassignAllFromStore(stores.getFirst());
        Assertions.assertTrue(() -> accountDatabaseFacade.listCurrentAccountStores().stream().noneMatch(s -> s.equals(stores.getFirst().id())));
        accountDatabaseFacade.logout();
        accountDatabaseFacade.login("varga.bence", "stocker2");
        Assertions.assertFalse(accountDatabaseFacade.listCurrentAccountStores().isEmpty());
        accountDatabaseFacade.logout();
        accountDatabaseFacade.login("kiss.anna", "cashier1");
        Assertions.assertTrue(accountDatabaseFacade.listCurrentAccountStores().isEmpty());
    }

    @Test
    void cannotRemoveNonExistentAccount() {
        accountDatabaseFacade.login("admin", "admin123");
        Assertions.assertThrows(AccountDatabaseCommand.NoSuchEntityException.class, () -> {
            accountDatabaseFacade.removeAccount(new AccountDTO("A", "a", "a", false, Role.MANAGER_ID));
        });
    }

    @Test
    void newRoleCannotHaveAccountsPermissionWithEmployeeLevel() {
        accountDatabaseFacade.login("admin", "admin123");
        Map<Role.View, Role.Access> stockerPro = new EnumMap<>(Role.View.class);
        stockerPro.put(Role.View.STORE_PRODUCTS, Role.Access.WRITE);
        stockerPro.put(Role.View.STORE_INVENTORY, Role.Access.WRITE);
        stockerPro.put(Role.View.ACCOUNTS, Role.Access.READ);
        RoleDTO illegalRole = new RoleDTO(null, "Stocker2", Role.Level.EMPLOYEE, stockerPro);
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            accountDatabaseFacade.addRole(illegalRole);
        });
    }

    @Test
    void updatedRoleCannotHaveAccountsPermissionWithEmployeeLevel() {
        accountDatabaseFacade.login("admin", "admin123");
        RoleDTO existing = accountDatabaseFacade.listRoles().stream().filter(r -> r.name().equals("Stocker")).findFirst().orElseThrow();
        Map<Role.View, Role.Access> stockerPro = new EnumMap<>(Role.View.class);
        stockerPro.put(Role.View.STORE_PRODUCTS, Role.Access.WRITE);
        stockerPro.put(Role.View.STORE_INVENTORY, Role.Access.WRITE);
        stockerPro.put(Role.View.ACCOUNTS, Role.Access.READ);
        RoleDTO illegalRole = new RoleDTO(existing.id(), existing.name(), existing.level(), stockerPro);
        Assertions.assertThrows(IllegalArgumentException.class, () -> {
            accountDatabaseFacade.updateRole(illegalRole);
        });
    }

    @Test
    void cannotRemoveRoleWithActiveAccounts() {
        accountDatabaseFacade.login("admin", "admin123");
        RoleDTO roleDTO = accountDatabaseFacade.listRoles().stream().filter(r -> r.name().equals("Stocker")).findFirst().orElseThrow();
        Assertions.assertThrows(AccountRules.RuleViolationException.class, () -> {
            accountDatabaseFacade.removeRole(roleDTO);
        });
    }
}
