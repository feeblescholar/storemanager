package com.feeblescholar.storemanager.accountdb.storage;

import com.feeblescholar.storemanager.accountdb.entities.Account;
import com.feeblescholar.storemanager.db.storage.ContainerDSLParser;
import org.jetbrains.annotations.NotNull;

public class AccountParser implements ContainerDSLParser<Account> {

    @Override
    public Account objectFromDSL(@NotNull String dsl) {
        Account account = new Account();
        String[] pairs = dsl.split("#");
        for (String pair : pairs) {
            String[] keyValue = pair.split(":", 2);
            String key = keyValue[0].trim();
            String value = keyValue[1].trim();
            if (value.isEmpty() || value.equalsIgnoreCase("null")) {
                continue;
            }
            switch (key) {
                case "id" -> account.setID(value);
                case "username" -> account.setUsername(value);
                case "password" -> account.setPassword(value);
                case "locked" -> account.setLocked(Boolean.parseBoolean(value));
                case "roleID" -> account.setRoleID(value);
                default -> throw new IllegalStateException("Unexpected key: " + key);
            }
        }
        return account;
    }
}
