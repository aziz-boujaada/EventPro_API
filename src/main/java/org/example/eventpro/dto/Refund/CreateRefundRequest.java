package org.example.eventpro.dto.Refund;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateRefundRequest(
        @NotNull(message = "Le paiement est obligatoire")
        @Positive(message = "L'identifiant du paiement doit être positif")
        Long paymentId,

        @NotNull(message = "Le montant du remboursement est obligatoire")
        @Positive(message = "Le montant du remboursement doit être positif")
        @Digits(integer = 10, fraction = 2, message = "Le montant du remboursement est invalide")
        BigDecimal amount,

        @Size(max = 255, message = "La raison ne doit pas dépasser 255 caractères")
        String reason
) {
}
