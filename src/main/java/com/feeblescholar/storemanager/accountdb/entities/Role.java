package com.feeblescholar.storemanager.accountdb.entities;

import com.feeblescholar.storemanager.db.entities.AbstractEntity;
import com.feeblescholar.storemanager.db.entities.Transferable;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;

/**
 * A set of view permissions. <i>OWNER</i> and <i>MANAGER</i> roles are built-in with fixed IDs, <i>EMPLOYEE</i> roles
 * are custom.
 */
public class Role extends AbstractEntity implements Transferable<RoleDTO> {
    public static final String OWNER_ID = "owner";
    public static final String MANAGER_ID = "manager";

    /**
     * Declared from highest to lowest, so a lower ordinal means a higher level.
     */
    public enum Level {
        OWNER,
        MANAGER,
        EMPLOYEE
    }

    /**
     * The declaration order is part of the DSL format (see <i>RoleParser</i>): reordering the views swaps the
     * permissions of already saved roles.
     */
    public enum View {
        STORES,
        EMPLOYEES,
        PRODUCTS,
        ACCOUNTS,
        STORE_EMPLOYEES,
        STORE_INVENTORY,
        STORE_PRODUCTS
    }

    /**
     * Declared from lowest to highest, so each access level includes the ones before it (<i>WRITE</i> implies
     * <i>READ</i>).
     */
    public enum Access {
        NONE('-'),
        READ('R'),
        WRITE('W');

        private final char symbol;

        Access(char symbol) {
            this.symbol = symbol;
        }

        public char getSymbol() {
            return symbol;
        }

        public static Access fromSymbol(char symbol) {
            for (Access access : values()) {
                if (access.symbol == symbol) {
                    return access;
                }
            }
            throw new IllegalArgumentException("Unknown access symbol: " + symbol);
        }
    }

    private String name;
    private Level level;
    private final EnumMap<View, Access> permissions;

    public Role() {
        super();
        permissions = new EnumMap<>(View.class);
        for (View view : View.values()) {
            permissions.put(view, Access.NONE);
        }
    }

    public Role(@NotNull String name, @NotNull Level level) {
        this();
        this.name = name;
        this.level = level;
    }

    public static Role owner() {
        Role owner = new Role("Owner", Level.OWNER);
        owner.setID(OWNER_ID);
        for (View view : View.values()) {
            owner.setPermission(view, Access.WRITE);
        }
        return owner;
    }

    public static Role manager() {
        Role manager = new Role("Store manager", Level.MANAGER);
        manager.setID(MANAGER_ID);
        manager.setPermission(View.STORES, Access.READ);
        manager.setPermission(View.ACCOUNTS, Access.WRITE);
        manager.setPermission(View.STORE_EMPLOYEES, Access.WRITE);
        manager.setPermission(View.STORE_INVENTORY, Access.WRITE);
        manager.setPermission(View.STORE_PRODUCTS, Access.WRITE);
        return manager;
    }

    @Override
    public RoleDTO toDTO() {
        return new RoleDTO(id, name, level, permissions);
    }

    /**
     * Updates the name and permissions. The level is fixed after creation. Views missing from the DTO are set to
     * <i>NONE</i>.
     */
    @Override
    public void updateFromDTO(@NotNull RoleDTO roleDTO) {
        name = roleDTO.name();
        for (View view : View.values()) {
            permissions.put(view, roleDTO.permissions().getOrDefault(view, Access.NONE));
        }
    }

    public boolean isBuiltIn() {
        return level != Level.EMPLOYEE;
    }

    /**
     * @return Whether this role has at least the given access to the given view.
     */
    public boolean allows(@NotNull View view, @NotNull Access access) {
        return permissions.get(view).compareTo(access) >= 0;
    }

    public String getName() {
        return name;
    }

    public void setName(@NotNull String name) {
        this.name = name;
    }

    public Level getLevel() {
        return level;
    }

    public void setLevel(@NotNull Level level) {
        this.level = level;
    }

    public Access getPermission(@NotNull View view) {
        return permissions.get(view);
    }

    public void setPermission(@NotNull View view, @NotNull Access access) {
        permissions.put(view, access);
    }
}
