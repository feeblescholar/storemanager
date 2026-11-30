package com.feeblescholar.accountdb.storage;

import com.feeblescholar.accountdb.entities.Account;
import com.feeblescholar.accountdb.entities.Role;
import com.feeblescholar.db.entities.Relation;
import com.feeblescholar.db.entities.RelationDTO;
import com.feeblescholar.db.storage.ContainerDSLGenerator;
import com.feeblescholar.db.storage.ContainerDSLParser;
import com.feeblescholar.db.storage.Junction;
import com.feeblescholar.db.storage.JunctionCommand;
import com.feeblescholar.db.storage.JunctionGenerator;
import com.feeblescholar.db.storage.JunctionParser;
import org.jetbrains.annotations.NotNull;

public class DefaultAccountStorageFactory implements AbstractAccountStorageFactory {

    @Override
    public AccountStorage createAccountStorage() {
        return new AccountStorage(new AccountParser(), new AccountGenerator());
    }

    @Override
    public RoleStorage createRoleStorage() {
        return new RoleStorage(new RoleParser(), new RoleGenerator());
    }

    @Override
    public JunctionCommand<RelationDTO> createAccountStoreJunction() {
        return new Junction<>(new JunctionParser(), new JunctionGenerator(), Relation::new);
    }

    @Override
    public AccountStorage createAccountStorage(@NotNull ContainerDSLParser<Account> customParser,
                                               @NotNull ContainerDSLGenerator<Account> customGenerator) {
        return new AccountStorage(customParser, customGenerator);
    }

    @Override
    public RoleStorage createRoleStorage(@NotNull ContainerDSLParser<Role> customParser,
                                         @NotNull ContainerDSLGenerator<Role> customGenerator) {
        return new RoleStorage(customParser, customGenerator);
    }

    @Override
    public Junction<Relation, RelationDTO> createAccountStoreJunction(
            @NotNull ContainerDSLParser<Relation> customParser,
            @NotNull ContainerDSLGenerator<Relation> customGenerator) {
        return new Junction<>(customParser, customGenerator, Relation::new);
    }
}
