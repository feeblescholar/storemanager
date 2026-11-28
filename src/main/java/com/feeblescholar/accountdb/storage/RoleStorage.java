package com.feeblescholar.accountdb.storage;

import com.feeblescholar.accountdb.entities.Role;
import com.feeblescholar.accountdb.entities.RoleDTO;
import com.feeblescholar.db.storage.AbstractStorage;
import com.feeblescholar.db.storage.ContainerDSLGenerator;
import com.feeblescholar.db.storage.ContainerDSLParser;
import com.feeblescholar.db.storage.StorageCommand;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Stores the built-in roles (created along with the storage) and the custom employee roles. <br>
 * Built-in roles cannot be updated or deleted, and employee roles cannot access the accounts view.
 */
public class RoleStorage extends AbstractStorage<Role> implements StorageCommand<RoleDTO> {
    public RoleStorage(@NotNull ContainerDSLParser<Role> parserStrategy,
                       @NotNull ContainerDSLGenerator<Role> generatorStrategy) {
        super(parserStrategy, generatorStrategy);
        add(Role.owner());
        add(Role.manager());
    }

    private static void validateEmployeeRole(@NotNull RoleDTO dto) {
        if (dto.permissions().getOrDefault(Role.View.ACCOUNTS, Role.Access.NONE) != Role.Access.NONE) {
            throw new IllegalArgumentException("Employee roles cannot access the accounts view.");
        }
    }

    private Role findCustomWithID(@NotNull String uuid) {
        Role role = findWithID(uuid);
        if (role.isBuiltIn()) {
            throw new IllegalStateException("Built-in roles cannot be modified: " + role.getName());
        }
        return role;
    }

    /**
     * Only employee roles can be created, as the built-in ones already exist. Like the username of accounts, the
     * level has to be set separately, as it is not updated from DTOs.
     */
    @Override
    public void create(@NotNull RoleDTO dto) {
        if (dto.level() != Role.Level.EMPLOYEE) {
            throw new IllegalArgumentException("Only employee roles can be created.");
        }
        validateEmployeeRole(dto);
        Role role = new Role();
        role.setLevel(Role.Level.EMPLOYEE);
        role.updateFromDTO(dto);
        add(role);
    }

    @Override
    public RoleDTO read(@NotNull String uuid) {
        return findWithID(uuid).toDTO();
    }

    @Override
    public List<RoleDTO> readAll() {
        return storage.values().stream().map(Role::toDTO).collect(Collectors.toCollection(ArrayList::new));
    }

    @Override
    public void update(@NotNull String uuid, @NotNull RoleDTO dto) {
        Role role = findCustomWithID(uuid);
        validateEmployeeRole(dto);
        role.updateFromDTO(dto);
    }

    @Override
    public void delete(@NotNull String uuid) {
        findCustomWithID(uuid);
        removeWithID(uuid);
    }

    /**
     * The built-in roles are not loaded from DSL, they are recreated instead, so they always match the code. Any
     * built-in role in the DSL (by level or by ID) is skipped.
     */
    @Override
    public void fromDSL(@NotNull String containerDSL) {
        super.fromDSL(containerDSL);
        List<Role> custom = storage.values().stream()
                .filter(r -> !r.isBuiltIn() && !r.getID().equals(Role.OWNER_ID) && !r.getID().equals(Role.MANAGER_ID))
                .toList();
        storage.clear();
        add(Role.owner());
        add(Role.manager());
        custom.forEach(this::add);
    }
}
