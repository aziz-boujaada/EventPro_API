package org.example.eventpro.dto.Payment;

import jakarta.validation.constraints.NotNull;
import org.example.eventpro.Enums.PaymentStatus;

public record UpdatePaymentStatusRequest(
        @NotNull(message = "Le statut du paiement est obligatoire")
        PaymentStatus status
) {
}
