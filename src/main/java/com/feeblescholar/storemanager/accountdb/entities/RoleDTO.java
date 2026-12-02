package com.feeblescholar.storemanager.accountdb.entities;

import java.util.Map;

public record RoleDTO(String id, String name, Role.Level level, Map<Role.View, Role.Access> permissions) {
    public RoleDTO {
        permissions = permissions == null ? Map.of() : Map.copyOf(permissions);
    }
}
