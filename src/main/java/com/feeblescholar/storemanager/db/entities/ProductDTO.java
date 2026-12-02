package com.feeblescholar.storemanager.db.entities;

public record ProductDTO(String id, String name, String description, String manufacturer, String supplier,
                         double purchasePrice, double sellingPrice) {}
