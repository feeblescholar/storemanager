package com.feeblescholar.accountdb;

import com.feeblescholar.accountdb.entities.AccountDTO;
import com.feeblescholar.accountdb.entities.Role;
import com.feeblescholar.accountdb.entities.RoleDTO;
import com.feeblescholar.accountdb.storage.AccountStorage;
import com.feeblescholar.accountdb.storage.RoleStorage;
import com.feeblescholar.db.entities.RelationDTO;
import com.feeblescholar.db.entities.StoreDTO;
import com.feeblescholar.db.storage.JunctionCommand;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class AccountDatabaseFacade implements AccountDatabaseCommand {
    private final AccountStorage accountStorage;
    private final RoleStorage roleStorage;
    private final JunctionCommand<RelationDTO> accountStoreJunction;
    private final AccountRules rules;
    private String currentAccountID;

    public AccountDatabaseFacade(@NotNull AccountStorage accountStorage,
                                 @NotNull RoleStorage roleStorage,
                                 @NotNull JunctionCommand<RelationDTO> accountStoreJunction) {
        this.accountStorage = accountStorage;
        this.roleStorage = roleStorage;
        this.accountStoreJunction = accountStoreJunction;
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
        catch (NoSuchElementException nse) {
            throw new NoSuchEntityException(nse.getMessage());
        }
    }

    private static void resolve(@NotNull Runnable operation) throws NoSuchEntityException {
        resolve(() -> {
            operation.run();
            return null;
        });
    }

    @Override
    public void load(@NotNull File directory) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void save(@NotNull File directory) {
        throw new UnsupportedOperationException();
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
        catch (NoSuchElementException nse) {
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
    public void assignAccountToStore(@NotNull StoreDTO storeDTO, @NotNull AccountDTO accountDTO) throws NoSuchEntityException {
        resolve(() -> {
            rules.checkStoreAssignment(requireLogin(), storeDTO.id(), accountDTO.id());
            accountStoreJunction.addRelation(new RelationDTO(null, storeDTO.id(), accountDTO.id()));
        });
    }

    @Override
    public void unassignAccountFromStore(@NotNull StoreDTO storeDTO, @NotNull AccountDTO accountDTO) throws NoSuchEntityException {
        resolve(() -> {
            rules.checkStoreAssignment(requireLogin(), storeDTO.id(), accountDTO.id());
            accountStoreJunction.removeRelation(storeDTO.id(), accountDTO.id());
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
        return stores.stream().filter(s -> withoutManager.contains(s.id())).collect(Collectors.toCollection(ArrayList::new));
    }
}
