package com.feeblescholar.accountdb.storage;

import com.feeblescholar.accountdb.entities.Account;
import com.feeblescholar.accountdb.entities.AccountDTO;
import com.feeblescholar.db.storage.AbstractStorage;
import com.feeblescholar.db.storage.ContainerDSLGenerator;
import com.feeblescholar.db.storage.ContainerDSLParser;
import com.feeblescholar.db.storage.StorageCommand;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

public class AccountStorage extends AbstractStorage<Account> implements StorageCommand<AccountDTO> {
    public AccountStorage(@NotNull ContainerDSLParser<Account> parserStrategy,
                          @NotNull ContainerDSLGenerator<Account> generatorStrategy) {
        super(parserStrategy, generatorStrategy);
    }

    /**
     * Unlike the other storages, the username has to be set separately, as it is not updated from DTOs.
     */
    @Override
    public void create(@NotNull AccountDTO dto) {
        if (storage.values().stream().anyMatch(a -> a.getUsername().equals(dto.username()))) {
            throw new IllegalStateException("Username already exists: " + dto.username());
        }
        Account account = new Account();
        account.setUsername(dto.username());
        account.updateFromDTO(dto);
        add(account);
    }

    @Override
    public AccountDTO read(@NotNull String uuid) {
        return findWithID(uuid).toDTO();
    }

    public AccountDTO readByUsername(@NotNull String username) {
        return storage.values().stream()
                .filter(a -> a.getUsername().equals(username))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("No account with username: " + username))
                .toDTO();
    }

    @Override
    public List<AccountDTO> readAll() {
        return storage.values().stream().map(Account::toDTO).collect(Collectors.toCollection(ArrayList::new));
    }

    public List<AccountDTO> readAllWithRole(@NotNull String roleID) {
        return storage.values().stream().filter(a -> roleID.equals(a.getRoleID())).map(Account::toDTO)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    @Override
    public void update(@NotNull String uuid, @NotNull AccountDTO dto) {
        findWithID(uuid).updateFromDTO(dto);
    }

    @Override
    public void delete(@NotNull String uuid) {
        removeWithID(uuid);
    }
}
