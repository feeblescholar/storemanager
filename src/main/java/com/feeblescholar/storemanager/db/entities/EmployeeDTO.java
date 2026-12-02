package com.feeblescholar.storemanager.db.entities;

import java.time.LocalDate;

public record EmployeeDTO(String id, String name, String position, int salary, boolean hasTaxExemption,
                          String exemptionName, LocalDate dateJoined, LocalDate dateTerminated) {
    /**
     * @throws IllegalArgumentException If the employee would be terminated before joining.
     */
    public EmployeeDTO {
        if (dateJoined != null && dateTerminated != null && dateTerminated.isBefore(dateJoined)) {
            throw new IllegalArgumentException("The termination date cannot be before the joining date.");
        }
    }
}
