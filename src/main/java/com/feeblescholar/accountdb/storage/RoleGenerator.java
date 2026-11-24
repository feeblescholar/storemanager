package com.feeblescholar.accountdb.storage;

import com.feeblescholar.accountdb.entities.Role;
import com.feeblescholar.db.storage.ContainerDSLGenerator;
import org.jetbrains.annotations.NotNull;

public class RoleGenerator implements ContainerDSLGenerator<Role> {

    @Override
    public String objectToDSL(@NotNull Role role) {
        return "id: " + role.getID() +
                " # name: " + role.getName() +
                " # level: " + role.getLevel() +
                " # permissions: " + generatePermissions(role);
    }

    /**
     * @see RoleParser
     */
    private static String generatePermissions(@NotNull Role role) {
        StringBuilder permissions = new StringBuilder();
        for (Role.View view : Role.View.values()) {
            permissions.append(role.getPermission(view).getSymbol());
        }
        return permissions.toString();
    }
}
