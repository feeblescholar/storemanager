package com.feeblescholar.storemanager.filehandler;

import com.feeblescholar.storemanager.db.DatabaseUnitTest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;

public class XMLHandlerUnitTest {
    private static FileHandler fileHandler;
    private static File targetDirectory;

    @BeforeAll
    static void setupHandler() {
        targetDirectory = Path.of("").toAbsolutePath().resolve("testing").toFile();
        if (!targetDirectory.exists() && !targetDirectory.mkdir()) {
            throw new RuntimeException("Directory cannot be created.");
        }
        AbstractFileHandlerFactory fileHandlerFactory = new FileHandlerFactory();
        fileHandler = fileHandlerFactory.createFileHandler(AbstractFileHandlerFactory.FileType.XML);
    }

    /** The test data is from the {@link DatabaseUnitTest} containers. */

    @Test
    void storeContainerRoundTrip() throws IOException {
        String dsl = "id: c4880c69-c41b-4c51-9f9d-4f161be04825 # name: Central # address: 1111 Budapest, Műegyetem rkp. 3. | id: 1b82c7ee-717a-48b0-a9e3-796816195f01 # name: Westend # address: 1062 Budapest, Váci út 1-3. | id: 7dd9ea8d-c0d9-4556-837c-2bf29bdefa65 # name: Debrecen # address: 4025 Debrecen, Piac utca 20.";
        fileHandler.writeToDirectory(targetDirectory, "store", dsl);
        Assertions.assertEquals(dsl, fileHandler.readFromDirectory(targetDirectory, "store"));
    }

    @Test
    void employeeContainerRoundTrip() throws IOException {
        String dsl = "id: ea3ddc5b-0a67-4009-a970-11569bad83a0 # name: Kiss Anna # position: Cashier # salary: 450000 # hasTaxExemption: false # exemptionName: null # dateJoined: 2022-03-01 # dateTerminated: null | id: 84eba13e-a6df-4256-8470-98216cf9089c # name: Nagy Péter # position: Warehouse worker # salary: 420000 # hasTaxExemption: true # exemptionName: Under 25 # dateJoined: 2023-09-15 # dateTerminated: null | id: b84eaa04-1221-485a-886d-597beb91e126 # name: Tóth Gábor # position: Shift lead # salary: 610000 # hasTaxExemption: false # exemptionName: null # dateJoined: 2019-06-10 # dateTerminated: null | id: 0d6a009f-9564-4a81-9cf9-c37e3cec55cf # name: Szabó Eszter # position: Cashier # salary: 440000 # hasTaxExemption: true # exemptionName: Mother of four # dateJoined: 2021-01-04 # dateTerminated: 2024-12-31";
        fileHandler.writeToDirectory(targetDirectory, "employee", dsl);
        Assertions.assertEquals(dsl, fileHandler.readFromDirectory(targetDirectory, "employee"));
    }

    @Test
    void productContainerRoundTrip() throws IOException {
        String dsl = "id: cb6de5b3-3a3c-4c50-a4a9-525cc106ea36 # name: Milk 1L # description: 2.8% UHT milk # manufacturer: Mizo # supplier: Sole-Mizo Zrt. # purchasePrice: 320.0 # sellingPrice: 449.0 | id: aaea8582-0b3b-40e5-92c2-85c94ccf7244 # name: Bread # description: White bread, 500g # manufacturer: Fornetti # supplier: Fornetti Kft. # purchasePrice: 410.0 # sellingPrice: 599.0 | id: 4b4686f9-5d4a-4a67-aa73-5183fc9dfd82 # name: Coffee # description: Ground coffee, 250g # manufacturer: Tchibo # supplier: Tchibo Budapest Kft. # purchasePrice: 1890.0 # sellingPrice: 2690.0 | id: 1bbe5c92-8684-4130-9db2-044b48f000e0 # name: Chocolate # description: Milk chocolate, 100g # manufacturer: Milka # supplier: Mondelez Hungária Kft. # purchasePrice: 390.0 # sellingPrice: 649.0";
        fileHandler.writeToDirectory(targetDirectory, "product", dsl);
        Assertions.assertEquals(dsl, fileHandler.readFromDirectory(targetDirectory, "product"));
    }

    @Test
    void storeEmployeeJunctionRoundTrip() throws IOException {
        String dsl = "id: 5c7a66df-f0b4-4570-9357-2d807bdb0d04 # uuid1: 1dcdd9f3-99b1-4cef-8954-477b5237f2b8 # uuid2: 61773854-f48d-46be-9bf6-a8220080d3db | id: c66d8e71-93f6-4dbe-b48a-b82c1f9bb48f # uuid1: 1dcdd9f3-99b1-4cef-8954-477b5237f2b8 # uuid2: a6e30c1e-5dd2-480f-b5c5-dfb3b43d2fe8 | id: 62265cad-a2a9-417d-8530-86373a7ccae5 # uuid1: a587da02-c5aa-484a-a65d-0ea2f336a547 # uuid2: 80db6cb1-7b60-47fa-ac04-cc6c16a32da2 | id: 39ca38ce-7ea9-4c6a-83a0-00b5f3fef678 # uuid1: a587da02-c5aa-484a-a65d-0ea2f336a547 # uuid2: 111b3f4a-77ec-4b6c-bd99-bbfce8d4e475";
        fileHandler.writeToDirectory(targetDirectory, "store_employee", dsl);
        Assertions.assertEquals(dsl, fileHandler.readFromDirectory(targetDirectory, "store_employee"));
    }

    @Test
    void inventoryJunctionRoundTrip() throws IOException {
        String dsl = "id: 23fddb41-0ade-4ae3-bfac-950a7365cad9 # uuid1: ae8ae850-1756-4172-a924-ee7f36a4f020 # uuid2: 317c08f9-d380-4fbd-b3fb-eb52c93842b8 # itemsOnDisplay: 24 # stock: 120 # itemsSold: 310 # lastShipment: 2026-11-20 # nextShipment: 2026-12-04 # shipmentAmount: 200 | id: b29dd2a9-12c0-4780-ab94-8c5c149ede55 # uuid1: ae8ae850-1756-4172-a924-ee7f36a4f020 # uuid2: 2d1eb31c-41f2-4e98-bf09-45e5cf8b6795 # itemsOnDisplay: 0 # stock: 0 # itemsSold: 0 # lastShipment: null # nextShipment: null # shipmentAmount: 0 | id: e720e6ef-bc84-4d0f-aeeb-7f9ba81a5642 # uuid1: ae8ae850-1756-4172-a924-ee7f36a4f020 # uuid2: f57c8100-26d4-4ba4-bc98-94a0d23c29df # itemsOnDisplay: 0 # stock: 0 # itemsSold: 0 # lastShipment: null # nextShipment: null # shipmentAmount: 0 | id: b7cc3e3e-0d32-435b-ab94-fb760b38a01e # uuid1: ae8ae850-1756-4172-a924-ee7f36a4f020 # uuid2: be78ebcc-fa76-4a00-8a42-23a41f8c10b2 # itemsOnDisplay: 0 # stock: 0 # itemsSold: 0 # lastShipment: null # nextShipment: null # shipmentAmount: 0 | id: fcdc7ef8-c939-4c52-b6a6-c8778ca72beb # uuid1: 719d8d7f-5eda-43c9-9141-ea7f3a77b000 # uuid2: 317c08f9-d380-4fbd-b3fb-eb52c93842b8 # itemsOnDisplay: 0 # stock: 0 # itemsSold: 0 # lastShipment: null # nextShipment: null # shipmentAmount: 0 | id: 1ac9ad90-e657-4823-90e6-aa74d0443427 # uuid1: 719d8d7f-5eda-43c9-9141-ea7f3a77b000 # uuid2: f57c8100-26d4-4ba4-bc98-94a0d23c29df # itemsOnDisplay: 0 # stock: 0 # itemsSold: 0 # lastShipment: null # nextShipment: null # shipmentAmount: 0";
        fileHandler.writeToDirectory(targetDirectory, "inventory", dsl);
        Assertions.assertEquals(dsl, fileHandler.readFromDirectory(targetDirectory, "inventory"));
    }

    @Test
    void revenueRoundTrip() throws IOException {
        String dsl = "id: 0fea0475-4b24-4811-ac48-3421b056bcd8 # storeID: 39882c8d-80ee-4402-b844-f262eff33883 # grossProfit: 39990.0 | id: 9886b0a3-f34d-4d18-b0b8-68cff111a5cb # storeID: 835835ae-f385-4e01-a201-a0c5c2504930 # grossProfit: 0.0 | id: 23250ccb-0f6c-47ca-a839-7f3166fe5dcf # storeID: 5b5949d0-dd04-45e6-9083-7c1e446ba826 # grossProfit: 0.0";
        fileHandler.writeToDirectory(targetDirectory, "store_gross_profit", dsl);
        Assertions.assertEquals(dsl, fileHandler.readFromDirectory(targetDirectory, "store_gross_profit"));
    }

    @Test
    void throwsOnUnexpectedContent() throws IOException {
        String dsl = "id: c4880c69-c41b-4c51-9f9d-4f161be04825 # name: Central # address <>: 1111 Budapest, Műegyetem rkp. 3.";
        fileHandler.writeToDirectory(targetDirectory, "invalid", dsl);
        Assertions.assertThrows(FileHandler.MalformedFileException.class, () -> {
           fileHandler.readFromDirectory(targetDirectory, "invalid");
        });
    }

    @AfterAll
    static void deleteDirectory() {
        for (File f : Objects.requireNonNull(targetDirectory.listFiles())) {
            if (!f.delete()) {
                throw new RuntimeException("Cannot delete file: " + f.getName());
            }
        }

        if (!targetDirectory.delete()) {
            throw new RuntimeException("Directory cannot be deleted.");
        }
    }
}
