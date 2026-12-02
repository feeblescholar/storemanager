package com.feeblescholar.storemanager.accountdb;

import com.feeblescholar.storemanager.accountdb.entities.AccountDTO;
import com.feeblescholar.storemanager.accountdb.entities.RoleDTO;
import com.feeblescholar.storemanager.db.entities.StoreDTO;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * Every operation except the startup and login ones is performed as the logged-in account, and throws
 * {@link IllegalStateException} if no account is logged in. <br>
 * Operations violating the account rules throw {@link AccountRules.PermissionDeniedException} or
 * {@link AccountRules.RuleViolationException}.
 */
public interface AccountDatabaseCommand {
    /**
     * Thrown when an operation refers to an account, role or store that does not exist.
     */
    class NoSuchEntityException extends RuntimeException {
        NoSuchEntityException(@NotNull String message) {
            super(message);
        }
    }

    /**
     * Thrown when the login fails.
     */
    class AuthenticationException extends RuntimeException {
        AuthenticationException(@NotNull String message) {
            super(message);
        }
    }

    /**
     * Replaces the contents of the database with the files in the given directory, and logs out the current
     * account. Every file is read before anything is replaced, and the old contents are restored if one cannot be
     * parsed, so on failure the database is left untouched.
     * @throws IOException If a file is missing, cannot be read or contains invalid data.
     */
    void load(@NotNull File directory) throws IOException;

    /**
     * Writes every container to its own file in the given directory, overwriting the existing ones.
     * @throws IOException If a file cannot be written.
     */
    void save(@NotNull File directory) throws IOException;

    /**
     * @return Whether the account database is empty, so the first owner has to be created.
     */
    boolean needsFirstOwner();

    /**
     * Checks that the loaded database can be used: a non-empty one needs an unlocked owner.
     * @throws AccountRules.RuleViolationException If the database is not empty, but has no unlocked owner.
     */
    void validateStartup();

    /**
     * Creates the first account of the database, which is automatically an unlocked owner.
     */
    void createFirstOwner(@NotNull String username, @NotNull String password);

    /**
     * Fails if an account is already logged in, the current one has to log out first.
     * @return The account that has been logged in.
     * @throws AuthenticationException If the credentials are invalid, the account is locked or an account is already
     * logged in.
     */
    AccountDTO login(@NotNull String username, @NotNull String password) throws AuthenticationException;

    /**
     * Logs out the current account. Does nothing if no account is logged in.
     */
    void logout();

    /**
     * @return Whether an account is logged in.
     */
    boolean isLoggedIn();

    /**
     * @return The logged-in account.
     */
    AccountDTO getCurrentAccount();

    /**
     * @return The role of the logged-in account.
     */
    RoleDTO getCurrentRole();

    /**
     * @return The IDs of the stores the logged-in account is assigned to.
     */
    List<String> listCurrentAccountStores();

    /**
     * Adds a new account. The ID of the DTO is ignored, as the account gets a generated one.
     * @throws NoSuchEntityException If the role of the account does not exist.
     */
    void addAccount(@NotNull AccountDTO accountDTO) throws NoSuchEntityException;

    /**
     * @return Every account.
     */
    List<AccountDTO> listAccounts();

    /**
     * Overwrites the values of the account with the given ID.
     * @throws NoSuchEntityException If the account does not exist.
     */
    void updateAccount(@NotNull AccountDTO accountDTO) throws NoSuchEntityException;

    /**
     * Deletes the account, and unassigns it from every store.
     * @throws NoSuchEntityException If the account does not exist.
     */
    void removeAccount(@NotNull AccountDTO accountDTO) throws NoSuchEntityException;

    /**
     * Adds a new custom role. The ID of the DTO is ignored, as the role gets a generated one.
     * @throws IllegalArgumentException If the role is not an employee role, or it can access the accounts view.
     */
    void addRole(@NotNull RoleDTO roleDTO);

    /**
     * @return Every role, the built-in ones first.
     */
    List<RoleDTO> listRoles();

    /**
     * Overwrites the values of the role with the given ID.
     * @throws NoSuchEntityException If the role does not exist.
     */
    void updateRole(@NotNull RoleDTO roleDTO) throws NoSuchEntityException;

    /**
     * Deletes the role, which must not be assigned to any account.
     * @throws NoSuchEntityException If the role does not exist.
     */
    void removeRole(@NotNull RoleDTO roleDTO) throws NoSuchEntityException;

    /**
     * Assigns the account to the store.
     * @throws NoSuchEntityException If the account does not exist.
     */
    void assignAccountToStore(@NotNull StoreDTO storeDTO, @NotNull AccountDTO accountDTO) throws NoSuchEntityException;

    /**
     * Removes the account from the store.
     * @throws NoSuchEntityException If the account does not exist.
     */
    void unassignAccountFromStore(@NotNull StoreDTO storeDTO,
                                  @NotNull AccountDTO accountDTO) throws NoSuchEntityException;

    /**
     * Removes every account from the store, e.g. as it is being deleted.
     * @throws NoSuchEntityException If the logged-in account no longer exists.
     */
    void unassignAllFromStore(@NotNull StoreDTO storeDTO) throws NoSuchEntityException;

    /**
     * @return The IDs of the stores the account is assigned to.
     * @throws NoSuchEntityException If the account does not exist.
     */
    List<String> listAccountStores(@NotNull AccountDTO accountDTO) throws NoSuchEntityException;

    /**
     * @param stores Every store, as the account database does not know them.
     * @return The given stores without an unlocked manager.
     */
    List<StoreDTO> listStoresWithoutManager(@NotNull List<StoreDTO> stores);
}
