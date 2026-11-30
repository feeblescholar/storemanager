package com.feeblescholar.accountdb;

import com.feeblescholar.accountdb.entities.AccountDTO;
import com.feeblescholar.accountdb.entities.Role;
import com.feeblescholar.accountdb.storage.AccountStorage;
import com.feeblescholar.accountdb.storage.RoleStorage;
import com.feeblescholar.db.entities.RelationDTO;
import com.feeblescholar.db.storage.JunctionCommand;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Validates account database operations against the rules that span multiple storages. <br>
 * Each <i>check</i> method returns normally if the operation is allowed, otherwise it throws without modifying
 * anything, so the caller can validate first and then delegate to the storages.
 */
public class AccountRules {
    /**
     * The acting account is not allowed to perform the operation.
     */
    public static class PermissionDeniedException extends RuntimeException {
        PermissionDeniedException(@NotNull String message) {
            super(message);
        }
    }

    /**
     * The operation would leave the account database in an invalid state.
     */
    public static class RuleViolationException extends RuntimeException {
        RuleViolationException(@NotNull String message) {
            super(message);
        }
    }

    private final AccountStorage accounts;
    private final RoleStorage roles;
    private final JunctionCommand<RelationDTO> accountStoreJunction;

    public AccountRules(@NotNull AccountStorage accounts, @NotNull RoleStorage roles,
                        @NotNull JunctionCommand<RelationDTO> accountStoreJunction) {
        this.accounts = accounts;
        this.roles = roles;
        this.accountStoreJunction = accountStoreJunction;
    }

    private Role.Level levelOf(@NotNull String roleID) {
        return roles.read(roleID).level();
    }

    private static boolean isActiveOwner(@NotNull AccountDTO account) {
        return Role.OWNER_ID.equals(account.roleID()) && !account.locked();
    }

    private long countActiveOwners() {
        return accounts.readAllWithRole(Role.OWNER_ID).stream().filter(a -> !a.locked()).count();
    }

    private Role.Access accountsAccessOf(@NotNull AccountDTO actor) {
        return roles.read(actor.roleID()).permissions().getOrDefault(Role.View.ACCOUNTS, Role.Access.NONE);
    }

    private void requireAccountsWrite(@NotNull AccountDTO actor) {
        if (accountsAccessOf(actor) != Role.Access.WRITE) {
            throw new PermissionDeniedException("You are not allowed to edit the account database.");
        }
    }

    /**
     * Owners can manage every account, managers can only manage employee accounts.
     */
    private void requireCanManage(@NotNull AccountDTO actor, @NotNull String targetRoleID) {
        if (levelOf(actor.roleID()) == Role.Level.MANAGER && levelOf(targetRoleID) != Role.Level.EMPLOYEE) {
            throw new PermissionDeniedException("Store managers can only manage employee accounts.");
        }
    }

    /**
     * Managers can only manage the accounts that share at least one of their stores.
     */
    private void requireSharedStore(@NotNull AccountDTO actor, @NotNull AccountDTO target) {
        if (levelOf(actor.roleID()) == Role.Level.MANAGER
                && storesOf(actor.id()).stream().noneMatch(storesOf(target.id())::contains)) {
            throw new PermissionDeniedException("Store managers can only manage accounts in their own stores.");
        }
    }

    private void requireRoleEditor(@NotNull AccountDTO actor) {
        if (levelOf(actor.roleID()) == Role.Level.EMPLOYEE) {
            throw new PermissionDeniedException("Only owners and store managers can edit roles.");
        }
    }

    /**
     * @return Whether the account database is empty, so the first owner has to be created.
     */
    public boolean needsFirstOwner() {
        return accounts.readAll().isEmpty();
    }

    /**
     * @throws RuleViolationException If the account database is not empty, but has no unlocked owner.
     */
    public void validateStartup() {
        if (!needsFirstOwner() && countActiveOwners() == 0) {
            throw new RuleViolationException("The account database has no unlocked owner.");
        }
    }

    public void checkCreateFirstOwner(@NotNull AccountDTO account) {
        if (!needsFirstOwner()) {
            throw new RuleViolationException("The first owner already exists.");
        }
        if (!isActiveOwner(account)) {
            throw new RuleViolationException("The first account has to be an unlocked owner.");
        }
    }

    public void checkReadAccounts(@NotNull String actorID) {
        if (accountsAccessOf(accounts.read(actorID)) == Role.Access.NONE) {
            throw new PermissionDeniedException("You are not allowed to read the account database.");
        }
    }

    /**
     * @throws java.util.NoSuchElementException If the role of the new account does not exist.
     */
    public void checkCreateAccount(@NotNull String actorID, @NotNull AccountDTO account) {
        AccountDTO actor = accounts.read(actorID);
        requireAccountsWrite(actor);
        roles.read(account.roleID());
        requireCanManage(actor, account.roleID());
    }

    /**
     * Users can only change the password of their own account.
     */
    public void checkUpdateAccount(@NotNull String actorID, @NotNull AccountDTO account) {
        AccountDTO actor = accounts.read(actorID);
        AccountDTO current = accounts.read(account.id());
        if (actor.id().equals(current.id())) {
            if (!Objects.equals(account.roleID(), current.roleID())) {
                throw new RuleViolationException("You are not allowed to change your own role.");
            }
            if (account.locked() != current.locked()) {
                throw new RuleViolationException("You are not allowed to lock yourself.");
            }
            return;
        }
        else if (!account.password().equals(current.password())) {
            throw new PermissionDeniedException("You can only change the password of your own account.");
        }
        requireAccountsWrite(actor);
        roles.read(account.roleID());
        requireCanManage(actor, current.roleID());
        requireCanManage(actor, account.roleID());
        requireSharedStore(actor, current);
    }

    public void checkDeleteAccount(@NotNull String actorID, @NotNull String accountID) {
        AccountDTO actor = accounts.read(actorID);
        AccountDTO target = accounts.read(accountID);
        if (actor.id().equals(target.id())) {
            throw new RuleViolationException("You cannot delete your own account.");
        }
        requireAccountsWrite(actor);
        requireCanManage(actor, target.roleID());
        requireSharedStore(actor, target);
    }

    /**
     * Applies to creating and updating roles. The built-in roles are protected by the storage itself.
     */
    public void checkEditRole(@NotNull String actorID) {
        requireRoleEditor(accounts.read(actorID));
    }

    public void checkDeleteRole(@NotNull String actorID, @NotNull String roleID) {
        checkEditRole(actorID);
        if (!accounts.readAllWithRole(roleID).isEmpty()) {
            throw new RuleViolationException("The role is still assigned to accounts.");
        }
    }

    /**
     * Applies to both assigning an account to a store and removing it from there. Owners cannot be assigned to
     * stores, and managers can only (un)assign employee accounts within their own stores.
     */
    public void checkStoreAssignment(@NotNull String actorID, @NotNull String storeID, @NotNull String accountID) {
        AccountDTO actor = accounts.read(actorID);
        AccountDTO target = accounts.read(accountID);
        requireAccountsWrite(actor);
        if (levelOf(target.roleID()) == Role.Level.OWNER) {
            throw new RuleViolationException("Owners cannot be assigned to stores.");
        }
        requireCanManage(actor, target.roleID());
        if (levelOf(actor.roleID()) == Role.Level.MANAGER && !storesOf(actorID).contains(storeID)) {
            throw new PermissionDeniedException("Store managers can only manage their own stores.");
        }
    }
    /**
     * Applies to removing stores. Only owners can remove stores.
     */
    public void checkRemoveStore(@NotNull String actorID) {
        AccountDTO actor = accounts.read(actorID);
        requireAccountsWrite(actor);
        if (levelOf(actor.roleID()) != Role.Level.OWNER) {
            throw new PermissionDeniedException("You are not allowed to remove stores.");
        }
    }

    /**
     * @return The IDs of the stores assigned to the given account.
     */
    public List<String> storesOf(@NotNull String accountID) {
        return accountStoreJunction.getRelationsWithChild(accountID).stream().map(RelationDTO::uuid1)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * @param storeIDs The IDs of every store, as the account database does not know them.
     * @return The IDs of the stores without an unlocked manager.
     */
    public List<String> storesWithoutManager(@NotNull Collection<String> storeIDs) {
        return storeIDs.stream()
                .filter(storeID -> accountStoreJunction.getRelationsWithParent(storeID).stream()
                        .map(r -> accounts.read(r.uuid2()))
                        .noneMatch(a -> Role.MANAGER_ID.equals(a.roleID()) && !a.locked()))
                .collect(Collectors.toCollection(ArrayList::new));
    }
}
