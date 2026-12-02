package com.feeblescholar.storemanager.accountdb.storage;

import com.feeblescholar.storemanager.accountdb.entities.Role;
import com.feeblescholar.storemanager.db.storage.ContainerDSLParser;
import org.jetbrains.annotations.NotNull;

public class RoleParser implements ContainerDSLParser<Role> {

    @Override
    public Role objectFromDSL(@NotNull String dsl) {
        Role role = new Role();
        String[] pairs = dsl.split("#");
        for (String pair : pairs) {
            String[] keyValue = pair.split(":", 2);
            String key = keyValue[0].trim();
            String value = keyValue[1].trim();
            if (value.isEmpty() || value.equalsIgnoreCase("null")) {
                continue;
            }
            switch (key) {
                case "id" -> role.setID(value);
                case "name" -> role.setName(value);
                case "level" -> role.setLevel(Role.Level.valueOf(value));
                case "permissions" -> parsePermissions(role, value);
                default -> throw new IllegalStateException("Unexpected key: " + key);
            }
        }
        return role;
    }

    /**
     * The format is one symbol per view, in the declaration order of {@link Role.View}: <i>W</i> for write,
     * <i>R</i> for read and <i>-</i> for none (e.g. <i>WR-WRRR</i>).
     */
    private static void parsePermissions(@NotNull Role role, @NotNull String permissions) {
        Role.View[] views = Role.View.values();
        if (permissions.length() != views.length) {
            throw new IllegalStateException("Expected " + views.length + " permissions, got: " + permissions);
        }
        for (int i = 0; i < views.length; i++) {
            role.setPermission(views[i], Role.Access.fromSymbol(permissions.charAt(i)));
        }
    }
}
