package com.feeblescholar.storemanager.db;

import com.feeblescholar.storemanager.db.entities.EmployeeDTO;
import com.feeblescholar.storemanager.db.entities.InventoryRelationDTO;
import com.feeblescholar.storemanager.db.entities.ProductDTO;
import com.feeblescholar.storemanager.db.entities.StoreDTO;
import com.feeblescholar.storemanager.db.entities.StoreGrossProfitDTO;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * Operations on the stores, employees and products, and on the relations between them. The gross profit of a store is
 * kept up to date by the database as its inventory or the prices change.
 */
public interface DatabaseCommand {
    /**
     * Thrown when an operation refers to an entity or a relation that does not exist.
     */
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

    /**
     * Adds a new store, with a gross profit of 0. The ID of the DTO is ignored, as the store gets a generated one.
     */
    void addStore(@NotNull StoreDTO storeDTO);

    /**
     * Adds a new employee. The ID of the DTO is ignored, as the employee gets a generated one.
     */
    void addEmployee(@NotNull EmployeeDTO employeeDTO);

    /**
     * Adds a new product. The ID of the DTO is ignored, as the product gets a generated one.
     */
    void addProduct(@NotNull ProductDTO productDTO);

    /**
     * @return Every store.
     */
    List<StoreDTO> listStores();

    /**
     * @return Every employee, whichever store they work in.
     */
    List<EmployeeDTO> listEmployees();

    /**
     * @return The employees of the store.
     * @throws NoSuchEntityException If the store or one of its employees does not exist.
     */
    List<EmployeeDTO> listStoreEmployees(@NotNull StoreDTO storeDTO) throws NoSuchEntityException;

    /**
     * @return Every product, whichever store sells it.
     */
    List<ProductDTO> listProducts();

    /**
     * @return The products in the inventory of the store.
     * @throws NoSuchEntityException If the store or one of its products does not exist.
     */
    List<ProductDTO> listStoreProducts(@NotNull StoreDTO storeDTO) throws NoSuchEntityException;

    /**
     * Makes the employee work in the store.
     * @throws NoSuchEntityException If the store or the employee does not exist.
     */
    void linkEmployeeToStore(@NotNull StoreDTO storeDTO,
                          @NotNull EmployeeDTO employeeDTO) throws NoSuchEntityException;

    /**
     * Removes the employee from the store, without deleting them.
     * @throws NoSuchEntityException If the store or the employee does not exist.
     */
    void unlinkEmployeeFromStore(@NotNull StoreDTO storeDTO,
                              @NotNull EmployeeDTO employeeDTO) throws NoSuchEntityException;

    /**
     * Adds the product to the inventory of the store, with no stock.
     * @throws NoSuchEntityException If the store or the product does not exist.
     */
    void addProductToStore(@NotNull StoreDTO storeDTO, @NotNull ProductDTO productDTO) throws NoSuchEntityException;

    /**
     * Removes the product from the inventory of the store, without deleting it.
     * @throws NoSuchEntityException If the store or the product does not exist.
     */
    void removeProductFromStore(@NotNull StoreDTO storeDTO,
                             @NotNull ProductDTO productDTO) throws NoSuchEntityException;

    /**
     * @return The inventory entry of the product in the store.
     * @throws NoSuchEntityException If the store or the product does not exist, or the product is not in the store.
     */
    InventoryRelationDTO getInventory(@NotNull StoreDTO storeDTO,
                                   @NotNull ProductDTO productDTO) throws NoSuchEntityException;

    /**
     * @return The inventory entries of the store, one for each of its products.
     */
    List<InventoryRelationDTO> listStoreInventory(@NotNull StoreDTO storeDTO);

    /**
     * Overwrites the inventory entry of the product in the store, identified by the store and product of the DTO.
     * @throws NoSuchEntityException If the store or the product does not exist, or the product is not in the store.
     */
    void updateInventory(@NotNull InventoryRelationDTO inventoryDTO) throws NoSuchEntityException;

    /**
     * Overwrites the values of the store with the given ID.
     * @throws NoSuchEntityException If the store does not exist.
     */
    void updateStore(@NotNull StoreDTO storeDTO) throws NoSuchEntityException;

    /**
     * Overwrites the values of the employee with the given ID.
     * @throws NoSuchEntityException If the employee does not exist.
     */
    void updateEmployee(@NotNull EmployeeDTO employeeDTO) throws NoSuchEntityException;

    /**
     * Overwrites the values of the product with the given ID, and recalculates the gross profit of the stores selling
     * it.
     * @throws NoSuchEntityException If the product does not exist.
     */
    void updateProduct(@NotNull ProductDTO productDTO) throws NoSuchEntityException;

    /**
     * Deletes the store along with its inventory, its gross profit and its employee links. The employees and the
     * products themselves are kept.
     * @throws NoSuchEntityException If the store does not exist.
     */
    void removeStore(@NotNull StoreDTO storeDTO) throws NoSuchEntityException;

    /**
     * Deletes the employee, and removes them from every store.
     * @throws NoSuchEntityException If the employee does not exist.
     */
    void removeEmployee(@NotNull EmployeeDTO employeeDTO) throws NoSuchEntityException;

    /**
     * Deletes the product, and removes it from the inventory of every store.
     * @throws NoSuchEntityException If the product does not exist.
     */
    void removeProduct(@NotNull ProductDTO productDTO) throws NoSuchEntityException;

    /**
     * The gross profits are maintained by the database: each store has one, recalculated as the sum of
     * <i>items sold * (selling price - purchase price)</i> over its inventory whenever it changes.
     */
    List<StoreGrossProfitDTO> listStoreGrossProfits();
}
