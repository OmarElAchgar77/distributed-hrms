package com.hrms.employee.entity.converter;

import com.hrms.employee.entity.ContractStatus;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class ContractStatusConverter
        implements AttributeConverter<ContractStatus, String> {

    @Override
    public String convertToDatabaseColumn(ContractStatus status) {
        if (status == null) {
            return null;
        }

        return switch (status) {
            case ACTIVE -> "ACTIF";
            case TERMINATED -> "TERMINE";
            case SUSPENDED -> "SUSPENDU";
        };
    }

    @Override
    public ContractStatus convertToEntityAttribute(String databaseValue) {
        if (databaseValue == null) {
            return null;
        }

        return switch (databaseValue) {
            case "ACTIF" -> ContractStatus.ACTIVE;
            case "TERMINE" -> ContractStatus.TERMINATED;
            case "SUSPENDU" -> ContractStatus.SUSPENDED;
            default -> throw new IllegalArgumentException(
                    "Unknown contract status: " + databaseValue
            );
        };
    }
}