package com.feeblescholar.storemanager.db.entities;

import org.jetbrains.annotations.NotNull;

public class Product extends AbstractEntity implements Transferable<ProductDTO> {

    private String name;
    private String description;
    private String manufacturer;
    private String supplier;
    private double purchasePrice;
    private double sellingPrice;

    public Product() {
        super();
    }

    public Product(@NotNull String name, @NotNull String description, @NotNull String manufacturer,
                   @NotNull String supplier, double purchasePrice, double sellingPrice) {
        super();
        this.name = name;
        this.description = description;
        this.manufacturer = manufacturer;
        this.supplier = supplier;
        this.purchasePrice = purchasePrice;
        this.sellingPrice = sellingPrice;
    }

    @Override
    public ProductDTO toDTO() {
        return new ProductDTO(id, name, description, manufacturer, supplier, purchasePrice, sellingPrice);
    }

    @Override
    public void updateFromDTO(@NotNull ProductDTO product) {
        name = product.name();
        description = product.description();
        manufacturer = product.manufacturer();
        supplier = product.supplier();
        purchasePrice = product.purchasePrice();
        sellingPrice = product.sellingPrice();
    }

    public String getName() {
        return name;
    }

    public void setName(@NotNull String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(@NotNull String description) {
        this.description = description;
    }

    public String getManufacturer() {
        return manufacturer;
    }

    public void setManufacturer(@NotNull String manufacturer) {
        this.manufacturer = manufacturer;
    }

    public String getSupplier() {
        return supplier;
    }

    public void setSupplier(@NotNull String supplier) {
        this.supplier = supplier;
    }

    public double getPurchasePrice() {
        return purchasePrice;
    }

    public void setPurchasePrice(double purchasePrice) {
        this.purchasePrice = purchasePrice;
    }

    public double getSellingPrice() {
        return sellingPrice;
    }

    public void setSellingPrice(double sellingPrice) {
        this.sellingPrice = sellingPrice;
    }
}
