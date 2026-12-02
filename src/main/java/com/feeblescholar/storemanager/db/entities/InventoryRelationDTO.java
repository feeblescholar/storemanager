package com.feeblescholar.storemanager.db.entities;

import java.time.LocalDate;

public record InventoryRelationDTO(String id, String uuid1, String uuid2, int itemsOnDisplay, int stock, int itemsSold,
                                   LocalDate lastShipment, LocalDate nextShipment, int shipmentAmount)
        implements RelationalDTO {
    /**
     * @throws IllegalArgumentException If the next shipment would arrive before the last one.
     */
    public InventoryRelationDTO {
        if (lastShipment != null && nextShipment != null && nextShipment.isBefore(lastShipment)) {
            throw new IllegalArgumentException("The next shipment cannot be before the last shipment.");
        }
    }
}
