package com.feeblescholar.db;

import com.feeblescholar.db.entities.EmployeeDTO;
import com.feeblescholar.db.entities.InventoryRelationDTO;
import com.feeblescholar.db.entities.ProductDTO;
import com.feeblescholar.db.entities.StoreDTO;
import com.feeblescholar.db.entities.StoreGrossProfitDTO;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.util.List;

public interface DatabaseCommand {
    class NoSuchEntityException extends RuntimeException {
        NoSuchEntityException(@NotNull String message) {
            super(message);
        }
    }

    /**
    * Replaces the contents of the database with the files in the given directory. Every file is read before
    * anything is replaced, and the old contents are restored if one cannot be parsed, so on failure the database
    * is left untouched.
    * @throws IOException If a file is missing, cannot be read or contains invalid data.
    */
    void load(@NotNull File directory) throws IOException;

    /**
    * Writes every container to its own file in the given directory, overwriting the existing ones.
    * @throws IOException If a file cannot be written.
    */
    void save(@NotNull File directory) throws IOException;

    void addStore(@NotNull StoreDTO storeDTO);

    void addEmployee(@NotNull EmployeeDTO employeeDTO);

    void addProduct(@NotNull ProductDTO productDTO);

    List<StoreDTO> listStores();

    List<EmployeeDTO> listEmployees();

    List<EmployeeDTO> listStoreEmployees(@NotNull StoreDTO storeDTO) throws NoSuchEntityException;

    List<ProductDTO> listProducts();

    List<ProductDTO> listStoreProducts(@NotNull StoreDTO storeDTO) throws NoSuchEntityException;

    void linkEmployeeToStore(@NotNull StoreDTO storeDTO,
                          @NotNull EmployeeDTO employeeDTO) throws NoSuchEntityException;

    void unlinkEmployeeFromStore(@NotNull StoreDTO storeDTO,
                              @NotNull EmployeeDTO employeeDTO) throws NoSuchEntityException;

    void addProductToStore(@NotNull StoreDTO storeDTO, @NotNull ProductDTO productDTO) throws NoSuchEntityException;

    void removeProductFromStore(@NotNull StoreDTO storeDTO,
                             @NotNull ProductDTO productDTO) throws NoSuchEntityException;

    InventoryRelationDTO getInventory(@NotNull StoreDTO storeDTO,
                                   @NotNull ProductDTO productDTO) throws NoSuchEntityException;

    List<InventoryRelationDTO> listStoreInventory(@NotNull StoreDTO storeDTO);

    void updateInventory(@NotNull InventoryRelationDTO inventoryDTO) throws NoSuchEntityException;

    void updateStore(@NotNull StoreDTO storeDTO) throws NoSuchEntityException;

    void updateEmployee(@NotNull EmployeeDTO employeeDTO) throws NoSuchEntityException;

    void updateProduct(@NotNull ProductDTO productDTO) throws NoSuchEntityException;

    void removeStore(@NotNull StoreDTO storeDTO) throws NoSuchEntityException;

    void removeEmployee(@NotNull EmployeeDTO employeeDTO) throws NoSuchEntityException;

    void removeProduct(@NotNull ProductDTO productDTO) throws NoSuchEntityException;

    /**
    * The gross profits are maintained by the database: each store has one, recalculated as the sum of
    * <i>items sold * (selling price - purchase price)</i> over its inventory whenever it changes.
    */
    List<StoreGrossProfitDTO> listStoreGrossProfits();
}
