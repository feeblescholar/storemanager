package com.feeblescholar.storemanager.accountdb;

import com.feeblescholar.storemanager.accountdb.entities.AccountDTO;
import com.feeblescholar.storemanager.accountdb.entities.Role;
import com.feeblescholar.storemanager.accountdb.entities.RoleDTO;
import com.feeblescholar.storemanager.accountdb.storage.AccountStorage;
import com.feeblescholar.storemanager.accountdb.storage.RoleStorage;
import com.feeblescholar.storemanager.db.entities.RelationDTO;
import com.feeblescholar.storemanager.db.entities.StoreDTO;
import com.feeblescholar.storemanager.db.storage.JunctionCommand;
import com.feeblescholar.storemanager.filehandler.FileHandler;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.Supplier;

public class AccountDatabaseFacade implements AccountDatabaseCommand {
    private static final String ACCOUNT_FILE = "accounts";
    private static final String ROLE_FILE = "roles";
    private static final String ACCOUNT_STORE_FILE = "account_store";

    private final AccountStorage accountStorage;
    private final RoleStorage roleStorage;
    private final JunctionCommand<RelationDTO> accountStoreJunction;
    private final FileHandler fileHandler;
    private final AccountRules rules;
    private String currentAccountID;

    public AccountDatabaseFacade(@NotNull AccountStorage accountStorage,
                                 @NotNull RoleStorage roleStorage,
                                 @NotNull JunctionCommand<RelationDTO> accountStoreJunction,
                                 @NotNull FileHandler fileHandler) {
        this.accountStorage = accountStorage;
        this.roleStorage = roleStorage;
        this.accountStoreJunction = accountStoreJunction;
        this.fileHandler = fileHandler;
        this.rules = new AccountRules(accountStorage, roleStorage, accountStoreJunction);
    }

    private String requireLogin() {
        if (currentAccountID == null) {
            throw new IllegalStateException("No account is logged in.");
        }
        return currentAccountID;
    }

    /**
     * Runs the operation, translating the storages' {@link NoSuchElementException} to {@link NoSuchEntityException}.
     */
    private static <T> T resolve(@NotNull Supplier<T> operation) throws NoSuchEntityException {
        try {
            return operation.get();
        }
        catch (NoSuchElementException e) {
            throw new NoSuchEntityException(e.getMessage());
        }
    }

    private static void resolve(@NotNull Runnable operation) throws NoSuchEntityException {
        resolve(() -> {
            operation.run();
            return null;
        });
    }

    private void replaceContents(@NotNull String accounts, @NotNull String roles, @NotNull String accountStores) {
        accountStorage.fromDSL(accounts);
        roleStorage.fromDSL(roles);
        accountStoreJunction.fromDSL(accountStores);
    }

    /**
     * Logs out the current account, as it might not exist in the loaded database.
     */
    @Override
    public void load(@NotNull File directory) throws IOException {
        String accounts = fileHandler.readFromDirectory(directory, ACCOUNT_FILE);
        String roles = fileHandler.readFromDirectory(directory, ROLE_FILE);
        String accountStores = fileHandler.readFromDirectory(directory, ACCOUNT_STORE_FILE);

        // A parser can still fail halfway through (e.g. on a hand-edited file), so the old contents are restored.
        String[] backup = {accountStorage.toDSL(), roleStorage.toDSL(), accountStoreJunction.toDSL()};
        try {
            replaceContents(accounts, roles, accountStores);
        }
        catch (RuntimeException e) {
            replaceContents(backup[0], backup[1], backup[2]);
            throw new IOException("Invalid data in " + directory + ": " + e.getMessage(), e);
        }
        logout();
    }

    @Override
    public void save(@NotNull File directory) throws IOException {
        fileHandler.writeToDirectory(directory, ACCOUNT_FILE, accountStorage.toDSL());
        fileHandler.writeToDirectory(directory, ROLE_FILE, roleStorage.toDSL());
        fileHandler.writeToDirectory(directory, ACCOUNT_STORE_FILE, accountStoreJunction.toDSL());
    }

    @Override
    public boolean needsFirstOwner() {
        return rules.needsFirstOwner();
    }

    @Override
    public void validateStartup() {
        rules.validateStartup();
    }

    @Override
    public void createFirstOwner(@NotNull String username, @NotNull String password) {
        AccountDTO owner = new AccountDTO(null, username, password, false, Role.OWNER_ID);
        rules.checkCreateFirstOwner(owner);
        accountStorage.create(owner);
    }

    @Override
    public AccountDTO login(@NotNull String username, @NotNull String password) throws AuthenticationException {
        if (currentAccountID != null) {
            throw new AuthenticationException("An account is already logged in.");
        }
        AccountDTO account;
        try {
            account = accountStorage.readByUsername(username);
        }
        catch (NoSuchElementException e) {
            throw new AuthenticationException("Invalid username or password.");
        }
        if (!account.password().equals(password)) {
            throw new AuthenticationException("Invalid username or password.");
        }
        if (account.locked()) {
            throw new AuthenticationException("This account is locked.");
        }
        currentAccountID = account.id();
        return account;
    }

    @Override
    public void logout() {
        currentAccountID = null;
    }

    @Override
    public boolean isLoggedIn() {
        return currentAccountID != null;
    }

    @Override
    public AccountDTO getCurrentAccount() {
        return accountStorage.read(requireLogin());
    }

    @Override
    public RoleDTO getCurrentRole() {
        return roleStorage.read(getCurrentAccount().roleID());
    }

    @Override
    public List<String> listCurrentAccountStores() {
        return rules.storesOf(requireLogin());
    }

    @Override
    public void addAccount(@NotNull AccountDTO accountDTO) throws NoSuchEntityException {
        resolve(() -> {
            rules.checkCreateAccount(requireLogin(), accountDTO);
            accountStorage.create(accountDTO);
        });
    }

    @Override
    public List<AccountDTO> listAccounts() {
        rules.checkReadAccounts(requireLogin());
        return accountStorage.readAll();
    }

    @Override
    public void updateAccount(@NotNull AccountDTO accountDTO) throws NoSuchEntityException {
        resolve(() -> {
            rules.checkUpdateAccount(requireLogin(), accountDTO);
            accountStorage.update(accountDTO.id(), accountDTO);
        });
    }

    @Override
    public void removeAccount(@NotNull AccountDTO accountDTO) throws NoSuchEntityException {
        resolve(() -> {
            rules.checkDeleteAccount(requireLogin(), accountDTO.id());
            accountStorage.delete(accountDTO.id());
        });
        accountStoreJunction.removeIfHasChild(accountDTO.id());
    }

    @Override
    public void addRole(@NotNull RoleDTO roleDTO) {
        rules.checkEditRole(requireLogin());
        roleStorage.create(roleDTO);
    }

    @Override
    public List<RoleDTO> listRoles() {
        rules.checkReadAccounts(requireLogin());
        return roleStorage.readAll();
    }

    @Override
    public void updateRole(@NotNull RoleDTO roleDTO) throws NoSuchEntityException {
        resolve(() -> {
            rules.checkEditRole(requireLogin());
            roleStorage.update(roleDTO.id(), roleDTO);
        });
    }

    @Override
    public void removeRole(@NotNull RoleDTO roleDTO) throws NoSuchEntityException {
        resolve(() -> {
            rules.checkDeleteRole(requireLogin(), roleDTO.id());
            roleStorage.delete(roleDTO.id());
        });
    }

    @Override
    public void assignAccountToStore(@NotNull StoreDTO storeDTO,
                                     @NotNull AccountDTO accountDTO) throws NoSuchEntityException {
        resolve(() -> {
            rules.checkStoreAssignment(requireLogin(), storeDTO.id(), accountDTO.id());
            accountStoreJunction.addRelation(new RelationDTO(null, storeDTO.id(), accountDTO.id()));
        });
    }

    @Override
    public void unassignAccountFromStore(@NotNull StoreDTO storeDTO,
                                         @NotNull AccountDTO accountDTO) throws NoSuchEntityException {
        resolve(() -> {
            rules.checkStoreAssignment(requireLogin(), storeDTO.id(), accountDTO.id());
            accountStoreJunction.removeRelation(storeDTO.id(), accountDTO.id());
        });
    }

    @Override
    public void unassignAllFromStore(@NotNull StoreDTO storeDTO) throws NoSuchEntityException {
        resolve(() -> {
            rules.checkRemoveStore(requireLogin());
            accountStoreJunction.removeAllChildren(storeDTO.id());
        });
    }

    @Override
    public List<String> listAccountStores(@NotNull AccountDTO accountDTO) throws NoSuchEntityException {
        return resolve(() -> {
            rules.checkReadAccounts(requireLogin());
            return rules.storesOf(accountStorage.read(accountDTO.id()).id());
        });
    }

    @Override
    public List<StoreDTO> listStoresWithoutManager(@NotNull List<StoreDTO> stores) {
        requireLogin();
        List<String> withoutManager = rules.storesWithoutManager(stores.stream().map(StoreDTO::id).toList());
        return stores.stream().filter(s -> withoutManager.contains(s.id())).toList();
    }
}
