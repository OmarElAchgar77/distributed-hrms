package com.example.leaveservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record BalanceAdjustmentRequest(
        @NotNull BigDecimal variation,   // positive = add days, negative = remove days
        @NotBlank String reason
) {}