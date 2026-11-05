package org.example.eventpro.dto.Refund;

import org.example.eventpro.Enums.RefundStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record RefundResponseDto(
        Long id,
        Long paymentId,
        BigDecimal amount,
        String reason,
        Instant requestDate,
        RefundStatus status
) {
}
