package com.feeblescholar.storemanager.accountdb.entities;

import com.feeblescholar.storemanager.db.entities.AbstractEntity;
import com.feeblescholar.storemanager.db.entities.Transferable;
import org.jetbrains.annotations.NotNull;

public class Account extends AbstractEntity implements Transferable<AccountDTO> {
    private String username;
    private String password;
    private boolean locked;
    private String roleID;

    public Account() {
        super();
    }

    public Account(@NotNull String username, @NotNull String password, @NotNull String roleID) {
        super();
        this.username = username;
        this.password = password;
        this.roleID = roleID;
    }

    @Override
    public AccountDTO toDTO() {
        return new AccountDTO(id, username, password, locked, roleID);
    }

    /**
     * Updates the password, lock state and role. The username is fixed after creation.
     */
    @Override
    public void updateFromDTO(@NotNull AccountDTO accountDTO) {
        password = accountDTO.password();
        locked = accountDTO.locked();
        roleID = accountDTO.roleID();
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(@NotNull String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(@NotNull String password) {
        this.password = password;
    }

    public boolean isLocked() {
        return locked;
    }

    public void setLocked(boolean locked) {
        this.locked = locked;
    }

    public String getRoleID() {
        return roleID;
    }

    public void setRoleID(@NotNull String roleID) {
        this.roleID = roleID;
    }
}
