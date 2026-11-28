package com.feeblescholar.accountdb;

import com.feeblescholar.accountdb.entities.AccountDTO;
import com.feeblescholar.accountdb.entities.RoleDTO;
import com.feeblescholar.db.entities.StoreDTO;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.List;

/**
 * Every operation except the startup and login ones is performed as the logged-in account, and throws
 * {@link IllegalStateException} if no account is logged in. <br>
 * Operations violating the account rules throw {@link AccountRules.PermissionDeniedException} or
 * {@link AccountRules.RuleViolationException}.
 */
public interface AccountDatabaseCommand {
    class NoSuchEntityException extends RuntimeException {
        NoSuchEntityException(String message) {
            super(message);
        }
    }

    class AuthenticationException extends RuntimeException {
        AuthenticationException(String message) {
            super(message);
        }
    }

    void load(@NotNull File directory);

    void save(@NotNull File directory);

    boolean needsFirstOwner();

    void validateStartup();

    /**
     * Creates the first account of the database, which is automatically an unlocked owner.
     */
    void createFirstOwner(@NotNull String username, @NotNull String password);

    /**
     * Fails if an account is already logged in, the current one has to log out first.
     */
    AccountDTO login(@NotNull String username, @NotNull String password) throws AuthenticationException;

    void logout();

    boolean isLoggedIn();

    AccountDTO getCurrentAccount();

    RoleDTO getCurrentRole();

    List<String> listCurrentAccountStores();

    void addAccount(@NotNull AccountDTO accountDTO) throws NoSuchEntityException;

    List<AccountDTO> listAccounts();

    void updateAccount(@NotNull AccountDTO accountDTO) throws NoSuchEntityException;

    void removeAccount(@NotNull AccountDTO accountDTO) throws NoSuchEntityException;

    void addRole(@NotNull RoleDTO roleDTO);

    List<RoleDTO> listRoles();

    void updateRole(@NotNull RoleDTO roleDTO) throws NoSuchEntityException;

    void removeRole(@NotNull RoleDTO roleDTO) throws NoSuchEntityException;

    void assignAccountToStore(@NotNull StoreDTO storeDTO, @NotNull AccountDTO accountDTO) throws NoSuchEntityException;

    void unassignAccountFromStore(@NotNull StoreDTO storeDTO, @NotNull AccountDTO accountDTO) throws NoSuchEntityException;

    List<String> listAccountStores(@NotNull AccountDTO accountDTO) throws NoSuchEntityException;

    /**
     * @param stores Every store, as the account database does not know them.
     * @return The given stores without an unlocked manager.
     */
    List<StoreDTO> listStoresWithoutManager(@NotNull List<StoreDTO> stores);
}
