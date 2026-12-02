package com.feeblescholar.storemanager.accountdb.storage;

import com.feeblescholar.storemanager.accountdb.entities.Account;
import com.feeblescholar.storemanager.accountdb.entities.Role;
import com.feeblescholar.storemanager.db.entities.Relation;
import com.feeblescholar.storemanager.db.entities.RelationDTO;
import com.feeblescholar.storemanager.db.storage.ContainerDSLGenerator;
import com.feeblescholar.storemanager.db.storage.ContainerDSLParser;
import com.feeblescholar.storemanager.db.storage.Junction;
import com.feeblescholar.storemanager.db.storage.JunctionCommand;
import org.jetbrains.annotations.NotNull;

/**
 * Creates the storages and the junction of the account database. The variants with a custom parser and generator
 * allow the DSL format to be replaced, the others use the default one.
 */
public interface AbstractAccountStorageFactory {

    /**
     * Creates the storage of the accounts.
     */
    AccountStorage createAccountStorage();

    /**
     * Creates the storage of the roles, which starts with the built-in ones.
     */
    RoleStorage createRoleStorage();

    /**
     * Assigns accounts to stores: the parent (<i>uuid1</i>) is the store, the child (<i>uuid2</i>) is the account.
     */
    JunctionCommand<RelationDTO> createAccountStoreJunction();

    /**
     * @see #createAccountStorage()
     */
    AccountStorage createAccountStorage(@NotNull ContainerDSLParser<Account> customParser,
                                        @NotNull ContainerDSLGenerator<Account> customGenerator);

    /**
     * @see #createRoleStorage()
     */
    RoleStorage createRoleStorage(@NotNull ContainerDSLParser<Role> customParser,
                                  @NotNull ContainerDSLGenerator<Role> customGenerator);

    /**
     * @see #createAccountStoreJunction()
     */
    Junction<Relation, RelationDTO> createAccountStoreJunction(
            @NotNull ContainerDSLParser<Relation> customParser,
            @NotNull ContainerDSLGenerator<Relation> customGenerator);
}
