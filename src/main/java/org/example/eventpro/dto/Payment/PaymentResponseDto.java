package org.example.eventpro.dto.Payment;

import org.example.eventpro.Enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponseDto(
        Long id,
        Long reservationId,
        String idempotencyKey,
        String reference,
        BigDecimal amount,
        Instant paymentDate,
        PaymentStatus status
) {
}
