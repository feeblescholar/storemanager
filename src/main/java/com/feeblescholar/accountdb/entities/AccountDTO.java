package com.feeblescholar.accountdb.entities;

public record AccountDTO(String id, String username, String password, boolean locked, String roleID) {}
