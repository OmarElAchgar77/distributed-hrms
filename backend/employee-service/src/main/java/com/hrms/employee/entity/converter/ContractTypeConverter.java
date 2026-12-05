package com.hrms.employee.entity.converter;

import com.hrms.employee.entity.ContractType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class ContractTypeConverter
        implements AttributeConverter<ContractType, String> {

    @Override
    public String convertToDatabaseColumn(ContractType contractType) {
        if (contractType == null) {
            return null;
        }

        return switch (contractType) {
            case PERMANENT -> "CDI";
            case FIXED_TERM -> "CDD";
            case INTERNSHIP -> "STAGE";
            case FREELANCE -> "FREELANCE";
        };
    }

    @Override
    public ContractType convertToEntityAttribute(String databaseValue) {
        if (databaseValue == null) {
            return null;
        }

        return switch (databaseValue) {
            case "CDI" -> ContractType.PERMANENT;
            case "CDD" -> ContractType.FIXED_TERM;
            case "STAGE" -> ContractType.INTERNSHIP;
            case "FREELANCE" -> ContractType.FREELANCE;
            default -> throw new IllegalArgumentException(
                    "Unknown contract type: " + databaseValue
            );
        };
    }
}