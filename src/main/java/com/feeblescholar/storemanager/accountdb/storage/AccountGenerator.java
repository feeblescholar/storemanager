package com.feeblescholar.storemanager.accountdb.storage;

import com.feeblescholar.storemanager.accountdb.entities.Account;
import com.feeblescholar.storemanager.db.storage.ContainerDSLGenerator;
import org.jetbrains.annotations.NotNull;

public class AccountGenerator implements ContainerDSLGenerator<Account> {

    @Override
    public String objectToDSL(@NotNull Account account) {
        return "id: " + account.getID() +
                " # username: " + account.getUsername() +
                " # password: " + account.getPassword() +
                " # locked: " + account.isLocked() +
                " # roleID: " + account.getRoleID();
    }
}
