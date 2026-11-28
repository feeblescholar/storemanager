package com.feeblescholar.accountdb.storage;

import com.feeblescholar.accountdb.entities.Account;
import com.feeblescholar.accountdb.entities.Role;
import com.feeblescholar.db.entities.Relation;
import com.feeblescholar.db.entities.RelationDTO;
import com.feeblescholar.db.storage.ContainerDSLGenerator;
import com.feeblescholar.db.storage.ContainerDSLParser;
import com.feeblescholar.db.storage.Junction;
import com.feeblescholar.db.storage.JunctionCommand;
import org.jetbrains.annotations.NotNull;

public interface AbstractAccountStorageFactory {

    AccountStorage createAccountStorage();

    RoleStorage createRoleStorage();

    /**
     * Assigns accounts to stores: the parent (<i>uuid1</i>) is the store, the child (<i>uuid2</i>) is the account.
     */
    JunctionCommand<RelationDTO> createAccountStoreJunction();

    AccountStorage createAccountStorage(@NotNull ContainerDSLParser<Account> customParser,
                                        @NotNull ContainerDSLGenerator<Account> customGenerator);

    RoleStorage createRoleStorage(@NotNull ContainerDSLParser<Role> customParser,
                                  @NotNull ContainerDSLGenerator<Role> customGenerator);

    /**
     * @see #createAccountStoreJunction()
     */
    Junction<Relation, RelationDTO> createAccountStoreJunction(@NotNull ContainerDSLParser<Relation> customParser,
                                                               @NotNull ContainerDSLGenerator<Relation> customGenerator);
}
